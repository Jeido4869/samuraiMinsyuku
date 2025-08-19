package com.example.samuraitravel.repository;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.samuraitravel.entity.User;


public interface UserRepository extends JpaRepository<User, Integer> {
	/**
	 * 指定されたメールアドレスに一致するユーザーを1件取得します。
	 *
	 * @param email 検索対象のメールアドレス
	 * @return 一致するユーザー（存在しない場合は null を返す可能性あり）
	 */
	public User findByEmail(String email);
	
	/**
	 * 名前またはふりがなのいずれかが指定キーワードに部分一致するユーザーを検索します。
	 *
	 * @param nameKeyword 名前に対する検索キーワード（例: "%太郎%" のようにワイルドカード付き）
	 * @param furiganaKeyword ふりがなに対する検索キーワード（例: "%タロウ%" のようにワイルドカード付き）
	 * @return 該当するユーザーのページ情報（ページング処理対応）
	 */
    public Page<User> findByNameLikeOrFuriganaLike(String nameKeyword, String furiganaKeyword, Pageable pageable);
}
