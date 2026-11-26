# Single-pass context degradation: notes (2026-11-20)

Primary (read arXiv abs / Chroma page): Chroma Context Rot; Lost in the Middle (2307.03172, TACL); RULER (2404.06654); NoLiMa (2502.05167, ICML 2025); GSM-IC (2302.00093, ICML 2023); GSM-DC (2505.18761); IFScale (2507.11538); Laban et al. (2505.06120).
Secondary (scripts/search only): Curse of Instructions / ManyIFEval; logprob calibration papers; robustness counter-evidence.

## Corrections of the Gemini script output
- NoLiMa id is 2502.05167 (2502.05166 is a colloid physics paper). Abstract: 13 models, 11 below 50% at 32K (script said 12/10).
- RULER authors: Hsieh et al. (NVIDIA), not "Cheng et al."; 17 models, 13 tasks.
- 2410.12972 is KCIF, not Curse of Instructions. ManyIFEval paper = "When Instructions Multiply" (Harada et al., arXiv 2509.21051, Findings of EMNLP 2025; earlier OpenReview title "Curse of Instructions"). The "GPT-4o 15%, Sonnet 44%" figures were not verified.
- Chroma: script's "cosine similarity across 5 embedding models" and "Claude conservative, GPT hallucinates" partly confirmed (page: Claude lowest hallucination, abstains; GPT highest hallucination).
- Script's "Lost in Conversation arXiv 2406.16044" is wrong; the right paper is 2505.06120 (Laban).

## Canonical vocabulary
context rot; effective context length vs claimed; lost in the middle (U-shaped / primacy-recency); needle-in-a-haystack (NIAH); literal matching vs latent (non-literal) association (NoLiMa); distractors / irrelevant context (GSM-IC, GSM-DC); instruction density (IFScale); multiple-instruction following (ManyIFEval); unreliability vs aptitude (Laban).

## Gaps
No primary study found that measures calibration/logprob versus context length with fixed distractors (search says: none found). Related: Mind the Confidence Gap 2502.11028 (distractors vs calibration, size dependent), 2509.25532 (verbalized confidence rises when claim is in context), 2505.21003 (many-shot ICL concentrates logit mass).
Counter-evidence for newer models: only secondary (Perplexity: aggregate stable, per-example instability); not verified.
