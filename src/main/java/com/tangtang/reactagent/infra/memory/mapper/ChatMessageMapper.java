package com.tangtang.reactagent.infra.memory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tangtang.reactagent.infra.memory.entity.ChatMessageEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ChatMessageMapper extends BaseMapper<ChatMessageEntity> {

    @Select("SELECT COALESCE(MAX(seq), 0) FROM chat_message WHERE session_id = #{sessionId}")
    Integer selectMaxSeq(@Param("sessionId") String sessionId);
}
