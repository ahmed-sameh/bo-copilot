# OPTIONAL / ADVANCED: real LoRA fine-tuning of Qwen3 on finetune-train.jsonl, then import into Ollama.
# Run in Google Colab (Runtime > Change runtime type > T4 GPU). Upload finetune-train.jsonl and finetune-val.jsonl.
# A 14B model fits a free T4 in 4-bit but is slow; start with Qwen3-8B (or 4B) to learn the process.
#
# Cell 1:
#   !pip install unsloth
#
# Cell 2: (this file)
from unsloth import FastLanguageModel
from unsloth.chat_templates import train_on_responses_only
from datasets import load_dataset
from trl import SFTTrainer, SFTConfig

BASE = "unsloth/Qwen3-8B-unsloth-bnb-4bit"     # or "unsloth/Qwen3-14B-unsloth-bnb-4bit"

model, tokenizer = FastLanguageModel.from_pretrained(BASE, max_seq_length=4096, load_in_4bit=True)
model = FastLanguageModel.get_peft_model(          # LoRA: train ~1% of the weights only
    model, r=16, lora_alpha=16, lora_dropout=0,
    target_modules=["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"])

def to_text(batch):
    return {"text": [tokenizer.apply_chat_template(m, tokenize=False, enable_thinking=False)
                     for m in batch["messages"]]}

data = load_dataset("json", data_files={"train": "finetune-train.jsonl", "eval": "finetune-val.jsonl"})
data = data.map(to_text, batched=True)

trainer = SFTTrainer(
    model=model, tokenizer=tokenizer,
    train_dataset=data["train"], eval_dataset=data["eval"],
    args=SFTConfig(dataset_text_field="text", per_device_train_batch_size=2, gradient_accumulation_steps=4,
                   num_train_epochs=3, learning_rate=2e-4, logging_steps=5, eval_strategy="epoch",
                   output_dir="outputs", report_to="none"))
# learn only from the assistant's answers, not from the long SOURCES text
trainer = train_on_responses_only(trainer, instruction_part="<|im_start|>user\n",
                                  response_part="<|im_start|>assistant\n")
trainer.train()

# Export one GGUF file that Ollama can load (q4_k_m = small and good quality)
model.save_pretrained_gguf("bo-copilot-gguf", tokenizer, quantization_method="q4_k_m")
# Then download the .gguf file from bo-copilot-gguf/ to your Mac and follow "Import into Ollama" in the guide.
