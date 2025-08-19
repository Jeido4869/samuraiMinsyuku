// 現在の日付を取得
let maxDate = new Date();

// maxDate を3か月後に設定
maxDate = maxDate.setMonth(maxDate.getMonth() + 3);

// flatpickr（カレンダーUI）を '#fromCheckinDateToCheckoutDate' に適用
flatpickr('#fromCheckinDateToCheckoutDate', {
	mode: "range",          // 日付範囲（チェックイン〜チェックアウト）を選択可能にする
	locale: 'ja',           // 日本語ローカライズ
	minDate: 'today',       // 選択可能な最小日付を今日に設定
	maxDate: maxDate,       // 選択可能な最大日付を3か月後に設定

	// カレンダーを閉じたときに呼ばれるイベント
	onClose: function(selectedDates, dateStr, instance) {
		// 選択された日付文字列を「から」で分割（例: "2025-08-02 から 2025-08-04"）
		const dates = dateStr.split(" から ");

		if (dates.length === 2) {
			// 両方の日付が選ばれている場合、それぞれのフォーム項目に設定
			document.querySelector("input[name='checkinDate']").value = dates[0];
			document.querySelector("input[name='checkoutDate']").value = dates[1];
		} else {
			// 片方しか選ばれていない、または選ばれていない場合は両方クリア
			document.querySelector("input[name='checkinDate']").value = '';
			document.querySelector("input[name='checkoutDate']").value = '';
		}
	}
});
