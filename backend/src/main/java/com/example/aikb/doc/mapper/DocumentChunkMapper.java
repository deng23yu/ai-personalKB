package com.example.aikb.doc.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aikb.doc.domain.DocumentChunk;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface DocumentChunkMapper extends BaseMapper<DocumentChunk> {

    @Delete("DELETE FROM kb_document_chunk WHERE document_id = #{documentId}")
    int physicalDeleteByDocumentId(@Param("documentId") Long documentId);
}
