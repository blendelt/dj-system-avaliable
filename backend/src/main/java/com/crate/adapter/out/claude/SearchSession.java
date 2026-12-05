package com.crate.adapter.out.claude;

import com.crate.application.progress.ProgressListener;

/** Uma pesquisa com o Claude usando a web. Pode ir pela API (chave) ou pelo Claude Code da máquina (login). */
public interface SearchSession {

    /** Roda a pesquisa e devolve todo o texto escrito pelo modelo. */
    String run(String systemPrompt, String userPrompt, ProgressListener listener);
}
