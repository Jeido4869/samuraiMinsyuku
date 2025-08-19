package com.example.samuraitravel.controller;



import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.example.samuraitravel.service.StripeService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.net.Webhook;


@Controller
public class StripeWebhookController {
	
	// Stripe決済に関するサービスクラス
	private final StripeService stripeService;
	
	// StripeのWebhookシークレット（署名検証に使用）
	// application.properties または application.yml に定義しておく必要がある
	@Value("${stripe.webhook-secret}")
	private String webhookSecret;
	
	// コンストラクタインジェクションでStripeServiceを受け取る
	public StripeWebhookController(StripeService stripeService) {
		this.stripeService = stripeService;
	}
	
	/**
	 * StripeのWebhookエンドポイント
	 * 決済完了やキャンセルなどのイベントを受け取る
	 * @param payload Stripeから送られてくるJSON本文
	 * @param sigHeader Stripeの署名ヘッダー（イベント改ざん検証用）
	 */
	@PostMapping("/stripe/webhook")
	public ResponseEntity<String> webhook(
			@RequestBody String payload,
			@RequestHeader("Stripe-Signature") String sigHeader) {
		
		Event event = null;
		
		try {
			// Stripeから送信されたイベントの署名を検証し、Eventオブジェクトを構築
			event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
		} catch (SignatureVerificationException e) {
			// 署名検証が失敗した場合（セキュリティ上重要）
			System.out.println("Webhookの署名シークレットが正しくありません。");
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
		}
		
		// イベントタイプが「checkout.session.completed」（支払い完了）だった場合の処理
		if ("checkout.session.completed".equals(event.getType())) {
			// 決済完了時の業務処理（注文確定、メール送信など）をサービスクラスで実行
			stripeService.processSessionCompleted(event);
		}
		
		// Stripeへ正常応答（200）を返す
		return new ResponseEntity<>("Success", HttpStatus.OK);
	}
}
