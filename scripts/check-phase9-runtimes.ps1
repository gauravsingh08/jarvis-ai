# Phase 9 multimodal runtime checks (Ollama vision + ComfyUI)
$ErrorActionPreference = "Continue"

Write-Host "=== Ollama ==="
try {
  $tags = Invoke-RestMethod http://localhost:11434/api/tags -TimeoutSec 5
  $names = $tags.models | ForEach-Object { $_.name }
  $names | ForEach-Object { Write-Host "  model: $_" }
  $vision = $names | Where-Object { $_ -match 'vl|llava|vision|moondream|minicpm-v|bakllava' }
  if ($vision) { Write-Host "VISION OK: $($vision -join ', ')" } else { Write-Host "VISION MISSING — run: ollama pull qwen2.5vl   (or llava)" }
} catch {
  Write-Host "OLLAMA DOWN: $($_.Exception.Message)"
}

Write-Host "`n=== ComfyUI ==="
$base = if ($env:COMFYUI_BASE_URL) { $env:COMFYUI_BASE_URL } else { "http://127.0.0.1:8188" }
try {
  $stats = Invoke-RestMethod "$base/system_stats" -TimeoutSec 5
  Write-Host "COMFYUI OK at $base"
  $stats | ConvertTo-Json -Depth 4 | Write-Host
} catch {
  Write-Host "COMFYUI DOWN at $base — start: python main.py --listen 127.0.0.1 --port 8188"
}

Write-Host "`n=== JARVIS image status ==="
try {
  Invoke-RestMethod http://localhost:8080/api/images/status -TimeoutSec 5 | ConvertTo-Json -Depth 5
} catch {
  Write-Host "Backend image status unavailable: $($_.Exception.Message)"
}

Write-Host "`n=== JARVIS vision status ==="
try {
  Invoke-RestMethod http://localhost:8080/api/vision/status -TimeoutSec 5 | ConvertTo-Json -Depth 5
} catch {
  Write-Host "Backend vision status unavailable: $($_.Exception.Message)"
}
