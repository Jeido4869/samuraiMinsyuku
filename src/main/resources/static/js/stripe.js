// Stripeの公開可能キーを使ってStripeオブジェクトを初期化（※秘密鍵ではなく公開キーを使う）
const stripe = Stripe('pk_test_51RsvK5E7XqeY93h6MkH3lAOhs1KcOpaamhA4YNJ9EN4ibgiswM8ECo2Jdd2IJTOVLLoo8Y1r18gf8oFsOjIxf3xy00zhYS1dj5');

// 決済ボタンのDOM要素を取得（例: <button id="paymentButton">支払う</button>）
const paymentButton = document.querySelector('#paymentButton');

// ボタンクリック時の処理を設定
paymentButton.addEventListener('click', () => {
	
	// StripeのCheckoutセッションへリダイレクト（sessionIdはサーバー側で発行したもの）
	stripe.redirectToCheckout({
		
		// サーバーからテンプレートに渡されたJavaScript変数
		sessionId: sessionId
	})
});