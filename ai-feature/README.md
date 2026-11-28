# AI feature data and tools

The code lives in `knowledge-service/` and `copilot-service/`. This folder holds what they use and how to evaluate them.

| Folder | What it is |
|---|---|
| `knowledge-docs/` | 18 synthetic bank documents (6 PDF + 12 Markdown) = the copilot's knowledge base. |
| `source-md/` | Markdown sources of the 6 PDFs (to edit and regenerate). |
| `eval/` | `eval-cases.json` (29 cases) + `run_eval.py` (repeatable evaluation, writes `results.md`). |
| `training/Modelfile` | Custom Ollama model `bo-copilot` (system prompt + few-shot + parameters). |
| `training/finetune-*.jsonl` | 92 chat examples for OPTIONAL LoRA fine-tuning, built by `build_finetune_dataset.py`. |
| `training/finetune_unsloth_colab.py` | OPTIONAL: fine-tune on Google Colab and export GGUF for Ollama. |

The step-by-step guide is the "AI feature guide" doc shared in the project thread.
