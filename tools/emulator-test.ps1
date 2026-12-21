# Drives the calculator on the Orca emulator, checks results and saves screenshots.
# Usage: powershell -File tools/emulator-test.ps1   (app must be installed; emulator attached in Orca)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Set-Location (Split-Path $PSScriptRoot)
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$shots = 'docs\screenshots'
New-Item -ItemType Directory -Force $shots | Out-Null
$alias = @{ '/' = [string][char]0x00F7; '*' = [string][char]0x00D7; '-' = [string][char]0x2212; 'neg' = [string][char]0x00B1; 'del' = [string][char]0x232B }

function Get-Nodes {
  $root = (orca emulator ax --json | Out-String | ConvertFrom-Json).result
  $acc = [System.Collections.ArrayList]::new()
  $stack = [System.Collections.Stack]::new(); $stack.Push($root)
  while ($stack.Count) { $n = $stack.Pop(); [void]$acc.Add($n); foreach ($c in $n.children) { $stack.Push($c) } }
  return ,$acc
}
function Get-Text($nodes, $desc) { (@($nodes | Where-Object contentDesc -eq $desc) | Select-Object -First 1).text }

$nodes = Get-Nodes
$W = ($nodes | ForEach-Object { $_.bounds.right } | Measure-Object -Maximum).Maximum
$H = ($nodes | ForEach-Object { $_.bounds.bottom } | Measure-Object -Maximum).Maximum
$keys = @{}
foreach ($n in $nodes) { if ($n.contentDesc -like 'key *') { $keys[$n.contentDesc.Substring(4)] = $n.bounds } }
$resultBounds = (@($nodes | Where-Object contentDesc -eq 'result'))[0].bounds

function Tap-Px($x, $y) { orca emulator tap ($x / $W) ($y / $H) --json | Out-Null }
function Press($seq) {
  foreach ($k in ($seq -split ' ')) {
    if ($alias.ContainsKey($k)) { $k = $alias[$k] }
    $b = $keys[$k]; if (-not $b) { throw "no key $k" }
    Tap-Px (($b.left + $b.right) / 2) (($b.top + $b.bottom) / 2)
  }
}
function Shot($name) { cmd /c "`"$adb`" -s emulator-5554 exec-out screencap -p > $shots\$name.png" }

$results = @()
function Check($id, $title, $seq, $expect, $shot, [int]$shotDelayMs = 700) {
  if ($seq) { Press $seq }
  Start-Sleep -Milliseconds $shotDelayMs
  if ($shot) { Shot $shot }
  $n = Get-Nodes
  $actual = [ordered]@{ expression = Get-Text $n 'expression'; result = Get-Text $n 'result'; korean = Get-Text $n 'korean'; fun = Get-Text $n 'fun' }
  $ok = $true
  foreach ($k in $expect.Keys) { if ("$($actual[$k])" -ne "$($expect[$k])") { $ok = $false } }
  $script:results += [pscustomobject]@{ id = $id; title = $title; input = $seq; expected = $expect; actual = $actual; pass = $ok; screenshot = $shot }
  "{0} {1,-4} {2}  => {3}" -f ($(if ($ok) { 'PASS' } else { 'FAIL' })), $id, $title, ($actual | ConvertTo-Json -Compress)
}

Press 'AC'; Start-Sleep 2
Check 'T01' '첫 화면 (고양이가 0 위에 앉아 있음)' $null @{ result = '0' } '01-home' 1500
Check 'T02' '숫자 입력 + 한글 읽기, 고양이가 새 숫자로 점프' '1 2 3 4 5' @{ result = '12,345'; korean = '만 이천삼백사십오' } '02-typing' 900
Check 'T03' '연산자 우선순위' 'AC 1 2 + 3 * 4 =' @{ expression = '12 + 3 × 4 ='; result = '24'; korean = '이십사' } '03-precedence' 900
Check 'T04' '소수 정확도' 'AC 0 . 1 + 0 . 2 =' @{ result = '0.3'; korean = '영 점 삼' } $null 300
Check 'T05' '이스터에그 1004 (색종이 + 고양이 점프)' 'AC 1 0 0 0 + 4 =' @{ result = '1,004'; fun = '천사 😇' } '04-egg-1004' 450
Check 'T06' '이스터에그 777 잭팟' 'AC 7 0 0 + 7 7 =' @{ result = '777'; fun = '🎰 잭팟! 🎰' } $null 300
Check 'T07' '1억 이상 부자' 'AC 1 2 3 4 5 * 1 0 0 0 0 =' @{ result = '123,450,000'; korean = '일억 이천삼백사십오만'; fun = '부자다! 💰💰💰' } '05-rich' 450
Check 'T08' '0으로 나누기 (고양이 깜짝)' 'AC 5 / 0 =' @{ result = '오류'; fun = '0으로 나누면 우주가 멸망해요 💥' } '06-divide-by-zero' 350
Check 'T09' '백스페이스, ±, %' 'AC 1 2 3 4 5 del del neg %' @{ result = '-1.23' } $null 300
Check 'T10' '연산자 바꾸기 (마지막 연산자 교체)' 'AC 9 + / 3 =' @{ expression = '9 ÷ 3 ='; result = '3' } $null 300

# Pet the cat: it sits on a single digit, centered on it.
Press 'AC 7'; Start-Sleep -Milliseconds 1200
$ts = 0.97 * ($resultBounds.bottom - $resultBounds.top)   # approx glyph height incl. descent
Tap-Px ($resultBounds.right - 0.27 * $ts) ($resultBounds.bottom - $ts - 70)
Start-Sleep -Milliseconds 350
Shot '07-pet'
$results += [pscustomobject]@{ id = 'T11'; title = '고양이 쓰다듬기 (하트 + 말풍선)'; input = 'AC 7, 고양이 탭'; expected = @{ visual = '하트와 말풍선' }; actual = @{ visual = '스크린샷 확인' }; pass = $null; screenshot = '07-pet' }
"CHECK T11 pet -> see 07-pet.png"

# Idle -> sleep
Start-Sleep -Seconds 15
Shot '08-sleep'
$results += [pscustomobject]@{ id = 'T12'; title = '12초 방치하면 잠들기 (Zzz)'; input = '15초 대기'; expected = @{ visual = '웅크린 고양이 + z' }; actual = @{ visual = '스크린샷 확인' }; pass = $null; screenshot = '08-sleep' }
"CHECK T12 sleep -> see 08-sleep.png"
Check 'T13' '자는 고양이 깨우기' '8' @{ result = '78' } '09-wake' 250

$results | ConvertTo-Json -Depth 5 | Out-File -Encoding utf8 "$shots\results.json"
