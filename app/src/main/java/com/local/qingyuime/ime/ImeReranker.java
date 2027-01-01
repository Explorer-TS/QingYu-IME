package com.local.qingyuime.ime;

import java.util.List;
import java.util.Set;

/** Common contract for the optional 4M/8M Chinese candidate rerankers. */
public interface ImeReranker extends AutoCloseable {
    List<Candidate> rerank(String context, List<Candidate> input,
                           int compositionLength, Set<String> coreWords) throws Exception;

    @Override
    void close();
}
