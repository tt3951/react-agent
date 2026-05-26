package com.tangtang.reactagent.infra.rag.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识库检索单条命中。
 * <p>
 * 同时充当：
 * <ul>
 *     <li>LLM 工具返回值（Jackson 自动序列化）</li>
 *     <li>前端"数据来源"展示数据（可点击定位到源文档）</li>
 * </ul>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class KbHit {
    /** 命中文本块内容 */
    private String content;
    /** 源文档唯一标识 */
    private String docId;
    /** 源文档原始文件名 */
    private String fileName;
    /** 该块在源文档中的顺序号（0 起） */
    private Integer chunkIndex;
    /** 余弦相似度评分（0~1） */
    private Double score;
}
