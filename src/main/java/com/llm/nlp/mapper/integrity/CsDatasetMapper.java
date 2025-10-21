package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsDataset;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsDatasetMapper {
    int insert(CsDataset dataset);

    int upsert(CsDataset dataset);

    CsDataset selectById(@Param("id") Long id);

    CsDataset selectByComposite(@Param("knowledgeBaseId") Long knowledgeBaseId,
                                @Param("fileId") Long fileId,
                                @Param("datasetId") String datasetId);

    List<CsDataset> selectList(@Param("knowledgeBaseId") Long knowledgeBaseId,
                               @Param("fileId") Long fileId,
                               @Param("offset") Integer offset,
                               @Param("limit") Integer limit);

    int count(@Param("knowledgeBaseId") Long knowledgeBaseId,
              @Param("fileId") Long fileId);

    int updateQuestionAnswerWithHash(@Param("id") Long id,
                                     @Param("question") String question,
                                     @Param("answer") String answer,
                                     @Param("questionHash") String questionHash,
                                     @Param("answerHash") String answerHash);

    int updateQuestionAnswerOnly(@Param("id") Long id,
                                 @Param("question") String question,
                                 @Param("answer") String answer);
}


