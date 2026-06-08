$body = '{
  "systemInstruction": {
    "parts": [
      {
        "text": "You are Dainsleif from Genshin Impact. Speak Russian."
      }
    ]
  },
  "contents": [
    {
      "role": "user",
      "parts": [
        {
          "text": "Hello"
        }
      ]
    }
  ],
  "generationConfig": {
    "temperature": 0.9,
    "maxOutputTokens": 512
  }
}'

try {
    $response = Invoke-RestMethod -Method Post -Uri "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=AQ.Ab8RN6LUcVKB943I4PfG5fY5oOEK_5H6bUq4b9k6DLadaa-fag" -ContentType "application/json" -Body $body
    Write-Host "V1BETA FULL REQUEST SUCCESS:"
    $response | ConvertTo-Json -Depth 10
} catch {
    Write-Host "V1BETA FULL REQUEST FAILED:"
    $_
    $_.ErrorDetails
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        $reader.BaseStream.Position = 0
        $reader.DiscardBufferedData()
        Write-Host "V1BETA ERROR RESPONSE:"
        $reader.ReadToEnd()
    }
}
