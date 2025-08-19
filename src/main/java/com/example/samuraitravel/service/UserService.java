package com.example.samuraitravel.service;

import java.util.Optional;

import jakarta.transaction.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.samuraitravel.entity.Role;
import com.example.samuraitravel.entity.User;
import com.example.samuraitravel.form.SignupForm;
import com.example.samuraitravel.form.UserEditForm;
import com.example.samuraitravel.repository.RoleRepository;
import com.example.samuraitravel.repository.UserRepository;

@Service
public class UserService {
	
	// ユーザー情報を操作するリポジトリ
	private final UserRepository userRepository;

	// ロール情報（ユーザーの権限）を操作するリポジトリ
	private final RoleRepository roleRepository;

	// パスワードをハッシュ化するためのエンコーダー（Spring Securityの機能）
	private final PasswordEncoder passwordEncoder;

	// コンストラクタインジェクションにより、必要な依存性（リポジトリやエンコーダー）を受け取る
	public UserService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder ) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncoder = passwordEncoder;
	}
	

	@Transactional // このメソッドはトランザクションとして実行され、途中で失敗すると全てロールバックされる
	public User createUser(SignupForm signupForm) {
		User user = new User(); // 新規ユーザーエンティティの作成

		// "ROLE_GENERAL"という名前のロールをDBから取得
		Role role = roleRepository.findByName("ROLE_GENERAL");

		// フォームからの入力値をUserエンティティにセット
		user.setName(signupForm.getName());
		user.setFurigana(signupForm.getFurigana());
		user.setPostalCode(signupForm.getPostalCode());
		user.setAddress(signupForm.getAddress());
		user.setPhoneNumber(signupForm.getPhoneNumber());
		user.setEmail(signupForm.getEmail());

		// パスワードはハッシュ化してから保存（セキュリティ対策）
		user.setPassword(passwordEncoder.encode(signupForm.getPassword()));

		// ロールとアカウントの有効状態を設定
		user.setRole(role);
		user.setEnabled(false); //ユーザーを無効にする

		// データベースにユーザー情報を保存し、保存されたエンティティを返す
		return userRepository.save(user);
	}
	
	// 変更したユーザー情報をデータベースに保存
	@Transactional
	public void updateUser(UserEditForm userEditForm, User user) {
		user.setName(userEditForm.getName());
		user.setFurigana(userEditForm.getFurigana());
		user.setPostalCode(userEditForm.getPostalCode());
		user.setAddress(userEditForm.getAddress());
		user.setPhoneNumber(userEditForm.getPhoneNumber());
		user.setEmail(userEditForm.getEmail());
		
		userRepository.save(user);
		
	}
    
    // メールアドレスが登録済みかどうかをチェックする
    public boolean isEmailRegistered(String email) {
    	User user = userRepository.findByEmail(email);
    	return user != null;    	
    }
    
    // パスワードとパスワード（確認用）の入力値が一致するかどうかをチェックする
    public boolean isSamePassword(String password, String passwordConfirmation) {
    	return password.equals(passwordConfirmation);
     }
    
    //ユーザーを有効にする
    @Transactional
    public void enableUser(User user) {
    	user.setEnabled(true);
    	userRepository.save(user);
    }
    
    //　メールアドレスが変更されたか確認
    public boolean isEmailChanged(UserEditForm userEditForm, User user) {
    	return !userEditForm.getEmail().equals(user.getEmail());
    }
    
    // 指定したメールアドレスを持つユーザーを取得する
    public User findUserByEmail(String email) {
    	return userRepository.findByEmail(email);
    }
    
    // すべてのユーザーをページングされた状態で取得する
    public Page<User> findAllUsers(Pageable pageable){
    	return userRepository.findAll(pageable);
    }
    
    // 指定されたキーワードを氏名またはフリガナに含むユーザーを、
    //ページングされた状態で取得する
    public Page<User> findUsersByNameLikeOrFuriganaLike(String nameKeyword, String furiganaKeyword, Pageable pageable){
    	return userRepository.findByNameLikeOrFuriganaLike("%" + nameKeyword + "%","%" +  furiganaKeyword + "%", pageable);
    }
    
    // 指定したidを持つユーザーを取得する
    public Optional<User> findUserById(Integer id) {
    	return userRepository.findById(id);
    }
}
