package com.llm.nlp.service;

import com.llm.nlp.entity.ApiDependency;

import java.util.List;

/**
 * Service for managing API dependency relationships.
 */
public interface ApiDependencyService {

    /**
     * Add dependency relationships for a specific API.
     * @param apiId      current API id
     * @param dependencyList list of dependencies (apiId populated inside)
     * @return true if success
     */
    boolean addDependencies(Long apiId, List<ApiDependency> dependencyList);

    /**
     * Update dependency relationships for a specific API (delete old -> insert new).
     * @param apiId api id
     * @param dependencyList new relationship list
     * @return true if success
     */
    boolean updateDependencies(Long apiId, List<ApiDependency> dependencyList);

    /**
     * Query dependency list for a specific API.
     */
    List<ApiDependency> getDependencies(Long apiId);
}
