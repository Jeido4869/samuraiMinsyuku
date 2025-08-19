package com.example.samuraitravel.service;


import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

import com.example.samuraitravel.entity.House;
import com.example.samuraitravel.entity.Reservation;
import com.example.samuraitravel.entity.User;
import com.example.samuraitravel.repository.HouseRepository;
import com.example.samuraitravel.repository.ReservationRepository;
import com.example.samuraitravel.repository.UserRepository;

@Service
public class ReservationService {
	
	private final ReservationRepository reservationRepository;
	private final HouseRepository houseRepository;
	private final UserRepository userRepository;
	
	public ReservationService(ReservationRepository reservationRepository, HouseRepository houseRepository, UserRepository userRepository) {
		this.reservationRepository = reservationRepository;
		this.houseRepository = houseRepository;
		this.userRepository = userRepository;
	}
	
	// 指定されたユーザーに紐づく予約を作成日時が新しい順に並べ替え、ページングされた状態で取得する
	public Page<Reservation> findReservationsByUserOrderByCreatedAtDesc(User user, Pageable pageable){
		return reservationRepository.findByUserOrderByCreatedAtDesc(user, pageable);
	}
	
	// チェックイン日がチェックアウト日よりも前の日付かどうかをチェックする
	public boolean isCheckinBeforeCheckout(LocalDate checkinDate, LocalDate checkoutDate) {
		return checkinDate.isBefore(checkoutDate);
	}
	
	// 宿泊人数が定員以下かどうかをチェックする
	public boolean isWithinCapacity(Integer numberOfPeople, Integer capacity) {
		return numberOfPeople <= capacity;
	}
	
	// チェックイン・チェックアウト日の入力に不備がない場合は以前の入力値を取得する
	public String getPreviousDates(LocalDate checkinDate, LocalDate checkoutDate, BindingResult bindingResult) {
		if(checkinDate != null && checkoutDate != null && !bindingResult.hasFieldErrors("checkinDate") && !bindingResult.hasFieldErrors("checkoutDate")) {
			DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
			String formattedCheckinDate = checkinDate.format(dateTimeFormatter);
			String formattedCheckoutDate = checkoutDate.format(dateTimeFormatter);
			
			return formattedCheckinDate + " から " + formattedCheckoutDate;
		}
		
		return "";
	}
	
	// 宿泊料金を計算する
	public Integer calculateAmount(LocalDate checkinDate, LocalDate checkoutDate, Integer price) {
		long numberOfNights = ChronoUnit.DAYS.between(checkinDate, checkoutDate);
		int amount = price * (int)numberOfNights;
		
		return amount;
	}
	
	// 予約のレコード数を取得する
	public long countReservations() {
		return reservationRepository.count();
	}
	
	// idが最も大きい予約を取得する
	public Reservation findFirstReservationByOrderByIdDesc() {
		return reservationRepository.findFirstByOrderByIdDesc();
	}
	
	// このメソッドは、セッションに保存された予約情報（文字列のMap）をもとに、予約エンティティを作成し、データベースに保存する処理。
	// @Transactional により、処理中に例外が発生した場合はロールバックされる。
	@Transactional
	public void createReservation(Map<String, String>sessionMetadata) {
		// 新しい予約エンティティを作成
		Reservation reservation = new Reservation();
		
		// セッションから取得した houseId（民宿ID）と userId（ユーザーID）を Integer に変換
		Integer houseId = Integer.valueOf(sessionMetadata.get("houseId"));
		Integer userId = Integer.valueOf(sessionMetadata.get("userId"));
		
		// DTOから渡された民宿IDをもとに民宿情報を取得（存在しない場合は例外をスロー）
		Optional<House> optionalHouse = houseRepository.findById(houseId);
		House house = optionalHouse.orElseThrow(() -> new EntityNotFoundException("指定されたIDの民宿が存在しません。"));
		
		// ユーザーIDから該当の User を取得（存在しなければ例外をスロー
		Optional<User> optionalUser = userRepository.findById(userId);
		User user = optionalUser.orElseThrow(() -> new EntityNotFoundException("指定されたユーザーが存在しません。"));
		
		// チェックイン日とチェックアウト日を LocalDate に変換
		LocalDate checkinDate = LocalDate.parse(sessionMetadata.get("checkinDate"));
		LocalDate checkoutDate = LocalDate.parse(sessionMetadata.get("checkoutDate")) ;
		
		// 宿泊人数と合計金額を Integer に変換
		Integer numberOfPeople = Integer.valueOf(sessionMetadata.get("numberOfPeople"));
		Integer amount = Integer.valueOf(sessionMetadata.get("amount"));
		
		// 取得した民宿情報を予約に紐付け
		reservation.setHouse(house);

		// 現在ログインしているユーザーを予約に紐付け
		reservation.setUser(user);

		// チェックイン日を設定
		reservation.setCheckinDate(checkinDate);

		// チェックアウト日を設定
		reservation.setCheckoutDate(checkoutDate);

		// 宿泊人数を設定
		reservation.setNumberOfPeople(numberOfPeople);

		// 合計金額を設定
		reservation.setAmount(amount);
		
		// 予約情報をデータベースに保存
		reservationRepository.save(reservation);
	}


}
