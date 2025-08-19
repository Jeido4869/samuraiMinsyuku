package com.example.samuraitravel.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.samuraitravel.entity.Faq;
import com.example.samuraitravel.service.FaqService;

@Controller
public class FaqController {

    private final FaqService faqService;

    // コンストラクタインジェクション
    public FaqController(FaqService faqService) {
        this.faqService = faqService;
    }

    /**
     * FAQ一覧ページ表示
     * @param keyword 検索キーワード（オプション）
     * @param page ページ番号（デフォルト0）
     */
    @GetMapping("/faqs")
    public String index(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {

        // 1ページあたり5件
        PageRequest pageable = PageRequest.of(page, 5);

        Page<Faq> faqs;

        if (keyword != null && !keyword.isEmpty()) {
            // キーワード検索
            faqs = faqService.findAllFaqs(keyword, pageable);
        } else {
            // 全件取得
            faqs = faqService.getAllFaqs(pageable);
        }

        model.addAttribute("faqs", faqs);
        model.addAttribute("keyword", keyword);

        // ビューを返す
        return "user/faq";
    }
}
