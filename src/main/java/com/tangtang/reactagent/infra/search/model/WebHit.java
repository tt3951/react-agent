package com.tangtang.reactagent.infra.search.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Web 搜索单条结果。
 * <p>
 * 既作为 LLM 工具返回值（Jackson 自动序列化为 JSON 让模型理解），
 * 也作为前端"数据来源"展示的数据结构。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WebHit {
    private String title;
    private String url;
    /** 摘要（snippet） */
    private String snippet;
    /** Tavily 评分（可空，部分 engine 不返回） */
    private Double score;
}
