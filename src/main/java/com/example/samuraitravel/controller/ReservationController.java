package com.example.samuraitravel.controller;

import java.time.LocalDate;
import java.util.Optional;

import jakarta.servlet.http.HttpSession;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.samuraitravel.dto.ReservationDTO;
import com.example.samuraitravel.entity.House;
import com.example.samuraitravel.entity.Reservation;
import com.example.samuraitravel.entity.User;
import com.example.samuraitravel.form.ReservationInputForm;
import com.example.samuraitravel.security.UserDetailsImpl;
import com.example.samuraitravel.service.HouseService;
import com.example.samuraitravel.service.ReservationService;
import com.example.samuraitravel.service.StripeService;





@Controller
public class ReservationController {
	
	private final ReservationService reservationService;
	private final HouseService houseService;
	private final StripeService stripeService;
	
	public ReservationController(ReservationService reservationService, HouseService houseService, StripeService stripeService) {
		this.reservationService = reservationService;
		this.houseService = houseService;
		this.stripeService = stripeService;
	}
	
	@GetMapping("/reservations")
	public String index(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			             @PageableDefault(page = 0, size = 10, sort = "id", direction = Direction.ASC)Pageable pageable,
			             Model model) {
		
		User user = userDetailsImpl.getUser();
		Page<Reservation> reservationPage = reservationService.findReservationsByUserOrderByCreatedAtDesc(user, pageable);
		
		model.addAttribute("reservationPage", reservationPage);
		
		return "reservations/index";
	}
	
	// 民宿予約の入力処理（バリデーションを含む）
	@PostMapping("/houses/{id}/reservations/input")
	public String input(@PathVariable(name = "id") Integer id,
	                    @ModelAttribute @Validated ReservationInputForm reservationInputForm, // フォーム入力値のバリデーション対象
	                    BindingResult bindingResult, // バリデーション結果
	                    RedirectAttributes redirectAttributes, // リダイレクト時にメッセージを送る
	                    HttpSession httpSession, // セッションを使ってデータを保持
	                    Model model) {

	    // 指定されたIDの民宿情報を取得
	    Optional<House> optionalHouse = houseService.findHouseById(id);

	    // 民宿が見つからない場合は一覧画面へリダイレクト
	    if (optionalHouse.isEmpty()) {
	        redirectAttributes.addFlashAttribute("errorMessage", "民宿が存在しません。");
	        return "redirect:/houses";
	    }

	    // チェックイン日・チェックアウト日を取得
	    LocalDate checkinDate = reservationInputForm.getCheckinDate();
	    LocalDate checkoutDate = reservationInputForm.getCheckoutDate();

	    // 民宿情報を取得（Optionalから中身を取り出す）
	    House house = optionalHouse.get();

	    // 宿泊人数と民宿の定員を取得
	    Integer numberOfPeople = reservationInputForm.getNumberOfPeople();
	    Integer capacity = house.getCapacity();

	    // チェックイン日がチェックアウト日以降の場合はエラーを追加
	    if (checkinDate != null && checkoutDate != null &&
	        !reservationService.isCheckinBeforeCheckout(checkinDate, checkoutDate)) {
	        
	        FieldError fieldError = new FieldError(
	            bindingResult.getObjectName(),
	            "checkinDate",
	            "チェックイン日はチェックアウト日よりも前の日付を選択してください。"
	        );
	        bindingResult.addError(fieldError);
	    }

	    // 宿泊人数が定員を超えている場合はエラーを追加
	    if (numberOfPeople != null &&
	        !reservationService.isWithinCapacity(numberOfPeople, capacity)) {
	        
	        FieldError fieldError = new FieldError(
	            bindingResult.getObjectName(),
	            "numberOfPeople",
	            "宿泊人数が定員を超えています。"
	        );
	        bindingResult.addError(fieldError);
	    }

	    // バリデーションエラーがあれば再度入力画面を表示
	    if (bindingResult.hasErrors()) {
	        // 以前選択された日付を文字列に変換して再表示用に渡す
	        String previousDates = reservationService.getPreviousDates(checkinDate, checkoutDate, bindingResult);

	        // ビューに必要なデータを追加
	        model.addAttribute("house", house);
	        model.addAttribute("reservationInputForm", reservationInputForm);
	        model.addAttribute("previousDates", previousDates);
	        model.addAttribute("errorMessage", "予約内容に不備があります。");

	        // 民宿詳細ページ（予約入力フォーム）へ戻る
	        return "houses/show";
	    }

	    // 宿泊料金を計算
	    Integer price = house.getPrice();
	    Integer amount = reservationService.calculateAmount(checkinDate, checkoutDate, price);

	    // 入力された予約情報をDTOに詰める
	    ReservationDTO reservationDTO = new ReservationDTO(
	        house.getId(),
	        checkinDate,
	        checkoutDate,
	        numberOfPeople,
	        amount
	    );

	    // セッションに予約情報を一時保存（確認画面で使用）
	    httpSession.setAttribute("reservationDTO", reservationDTO);

	    // 確認画面へリダイレクト
	    return "redirect:/reservations/confirm";
	}
	
	// 予約確認画面の表示処理
	@GetMapping("/reservations/confirm")
	public String confirm(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl, RedirectAttributes redirectAttributes, HttpSession httpSession, Model model) {
	    
	    // セッションから予約情報（DTO）を取得
	    ReservationDTO reservationDTO = (ReservationDTO) httpSession.getAttribute("reservationDTO");
	    
	    // セッションに予約情報が存在しない場合（例：タイムアウトや直アクセス）
	    if (reservationDTO == null) {
	        // エラーメッセージをリダイレクト先に渡す
	        redirectAttributes.addFlashAttribute("errorMessage", "セッションがタイムアウトしました。もう一度入力してください。");
	        
	        // 民宿一覧画面へリダイレクト
	        return "redirect:/houses";
	    }
	    
	    // ログイン中のユーザー情報を取得（支払い処理やメタデータ用）
	    User user = userDetailsImpl.getUser();
	    
	    // Stripeの支払いセッションを作成（商品名・金額・メタデータなどをStripeに送信）
	    String sessionId = stripeService.createStripeSession(reservationDTO, user);
	    

	    // 予約情報とStripeのセッションIDを画面に渡す
	    model.addAttribute("reservationDTO", reservationDTO);
	    model.addAttribute("sessionId", sessionId);
	    
	    // 予約確認画面（reservations/confirm.html）を表示
	    return "reservations/confirm";
	}

/*
	@PostMapping("/reservations/create")
	public String create(
	        @AuthenticationPrincipal UserDetailsImpl userDetailsImpl,  // 認証済みユーザー情報を取得
	        RedirectAttributes redirectAttributes,                     // リダイレクト時に一時的なメッセージを渡す
	        HttpSession httpSession) {                                 // セッションから予約情報を取得するための引数

	    // セッションから予約情報（DTO）を取得
	    ReservationDTO reservationDTO = (ReservationDTO) httpSession.getAttribute("reservationDTO");
	    
	    // セッションに予約情報が存在しない場合（タイムアウトなど）
	    if (reservationDTO == null) {
	        // フラッシュ属性でエラーメッセージを設定（次の画面で1回だけ表示される）
	        redirectAttributes.addFlashAttribute("errorMessage", "セッションがタイムアウトしました。もう一度予約内容を入力してください。");
	        
	        // 民宿一覧画面にリダイレクト
	        return "redirect:/houses";
	    }

	    // ログイン中のユーザー情報を取得
	    User user = userDetailsImpl.getUser();

	    // 予約サービスを使って予約情報をDBに保存
	    reservationService.createReservation(reservationDTO, user);
	    
	    // セッション内の予約情報を削除（不要になったため）
	    httpSession.removeAttribute("reservationDTO");

	    // 予約一覧ページにリダイレクトし、クエリパラメータで予約完了を通知
	    return "redirect:/reservations?reserved";
	}
*/
}
