Add-Type -AssemblyName System.Net.Http

$body = '{"message":"Say hello in exactly 3 words.","model":"llama3.2","temperature":0.5}'
$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [System.TimeSpan]::FromSeconds(120)
$content = New-Object System.Net.Http.StringContent($body, [System.Text.Encoding]::UTF8, "application/json")
$sw = [System.Diagnostics.Stopwatch]::StartNew()

$response = $client.PostAsync("http://localhost:8080/api/chat/stream", $content).Result
"Status: $($response.StatusCode)"

$stream = $response.Content.ReadAsStreamAsync().Result
$reader = New-Object System.IO.StreamReader -ArgumentList $stream, ([System.Text.Encoding]::UTF8)
$buffer = New-Object char[] 64

while (-not $reader.EndOfStream) {
    $count = $reader.Read($buffer, 0, $buffer.Length)
    if ($count -gt 0) {
        $text = -join $buffer[0..($count - 1)]
        Write-Host "[+$($sw.ElapsedMilliseconds)ms] $text" -NoNewline
    }
}

Write-Host ""
"Total time: $($sw.ElapsedMilliseconds)ms"
