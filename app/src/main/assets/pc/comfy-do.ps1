$ProgressPreference = 'SilentlyContinue'
# One request to ComfyBox on this PC, run over SSH. The last line printed is the result: "OK ..." or "ERR ...".
# ComfyBox does the work itself, exactly as if its own button had been pressed, so everything started this
# way shows up in ComfyBox (progress, results, record, averages). The request is a file in ComfSave\remote.
#   start     turn ComfyUI on (ComfyBox is started first when it is not running)
#   stop      turn ComfyUI off
#   adjust    __COUNT__ more run(s) of one workflow tab, or fewer when below zero (which tab: $wanted below)
#   planone   keep generating that workflow for __COUNT__ minutes;  planeach: every open workflow in turn
#   planstop  end "keep generating" (what is being made is finished)
#   stopall   stop everything that is queued or running
#   whendone  once everything is made: __COUNT__ = 1 turn the PC off, 2 put it to sleep (hibernate), 0 nothing
# When ComfyBox answers, its state is printed too (a BOX line, see comfy.ps1), so the Mac app shows it at once.
#   quit      close ComfyBox (ComfyUI is turned off first, the way ComfyBox does it, so no question pops up there)
$action = '__ACTION__'
$count = __COUNT__
$exe = '__COMFYBOX_EXE__'
$wanted = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('__FLOW__'))
$dir = Join-Path (Join-Path (Split-Path $exe) 'ComfSave') 'remote'
Add-Type -AssemblyName System.Web.Extensions
$ser = New-Object System.Web.Script.Serialization.JavaScriptSerializer
$ser.MaxJsonLength = [int]::MaxValue; $ser.RecursionLimit = 1000
# What ComfyBox said about itself, as one line for the Mac app (id and name are base64 of UTF-8).
function B64($text) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$text)) }
function Box-Line($state) {
  $parts = @()
  foreach ($f in @($state['flows'])) {
    if (-not $f) { continue }
    $parts += (B64 $f['id']) + ',' + (B64 $f['name']) + ',' + [int]$f['average'] + ',' + [int][bool]$f['live'] + ',' + [int]$f['wanted'] + ',' + [int]$f['queued'] + ',' + [int]$f['asked'] + ',' + [int]$f['got'] + ',' + [int][bool]$f['running']
  }
  'BOX|1|' + $state['comfyui'] + '|' + ($parts -join ';') + '|' + [int64]$state['plan_until'] + '|' + $state['plan_mode'] + '|' + [int]$state['percent'] + '|' + [int]$state['done'] + '|' + $state['when_done']
}
function Running { [bool](Get-Process -Name ([IO.Path]::GetFileNameWithoutExtension($exe)) -ErrorAction SilentlyContinue) }
# Hand ComfyBox one request and wait for its answer ($null when none comes in time).
function Ask($request, $seconds) {
  if (-not (Test-Path $dir)) { return $null }
  $id = [guid]::NewGuid().ToString('N')
  $req = Join-Path $dir "$id.req.json"; $ans = Join-Path $dir "$id.ans.json"; $tmp = Join-Path $dir "$id.tmp"
  try {
    [IO.File]::WriteAllText($tmp, $ser.Serialize($request), (New-Object Text.UTF8Encoding $false))
    Rename-Item -LiteralPath $tmp -NewName "$id.req.json"
    for ($i = 0; $i -lt $seconds * 5; $i++) {
      Start-Sleep -Milliseconds 200
      if (Test-Path -LiteralPath $ans) {
        try {
          $text = [IO.File]::ReadAllText($ans, [Text.Encoding]::UTF8)
          Remove-Item -LiteralPath $ans -ErrorAction SilentlyContinue
          return $ser.DeserializeObject($text)
        } catch { }
      }
    }
  } catch { }
  Remove-Item -LiteralPath $req, $tmp -ErrorAction SilentlyContinue
  return $null
}

try {
  if ($action -eq 'quit') {
    if (-not (Running)) { 'OK quit'; exit 0 }
    $state = Ask @{ action = 'status' } 4
    if ($state -and $state['state']['comfyui'] -ne 'idle') {
      [void](Ask @{ action = 'stop' } 8)
      for ($i = 0; $i -lt 45; $i++) {
        Start-Sleep -Seconds 1
        $state = Ask @{ action = 'status' } 3
        if ($state -and $state['state']['comfyui'] -eq 'idle') { break }
      }
      if (-not $state -or $state['state']['comfyui'] -ne 'idle') { 'ERR comfyui did not stop'; exit 4 }
    }
    # Ask the window to close, from the signed-in user's session (never a forced kill).
    $a = New-ScheduledTaskAction -Execute 'taskkill.exe' -Argument ('/im "' + [IO.Path]::GetFileName($exe) + '"')
    $p = New-ScheduledTaskPrincipal -UserId "$env:COMPUTERNAME\$env:USERNAME" -LogonType Interactive
    Register-ScheduledTask -TaskName 'RemoteHubComfy' -Action $a -Principal $p -Force | Out-Null
    Start-ScheduledTask -TaskName 'RemoteHubComfy'
    for ($i = 0; $i -lt 25 -and (Running); $i++) { Start-Sleep -Seconds 1 }
    if (Running) { 'ERR comfybox did not close'; exit 5 }
    'OK quit'; exit 0
  }
  if (-not (Running)) {
    if ($action -ne 'start') { 'ERR comfybox not running'; exit 2 }
    # Start ComfyBox in the signed-in user's session, then wait until it answers.
    $a = New-ScheduledTaskAction -Execute 'explorer.exe' -Argument ('"' + $exe + '"')
    $p = New-ScheduledTaskPrincipal -UserId "$env:COMPUTERNAME\$env:USERNAME" -LogonType Interactive
    Register-ScheduledTask -TaskName 'RemoteHubComfy' -Action $a -Principal $p -Force | Out-Null
    Start-ScheduledTask -TaskName 'RemoteHubComfy'
    $ready = $false
    for ($i = 0; $i -lt 20 -and -not $ready; $i++) { Start-Sleep -Seconds 1; if (Ask @{ action = 'status' } 2) { $ready = $true } }
    if (-not $ready) { 'ERR comfybox did not answer'; exit 3 }
  }
  $request = @{ action = $action }
  if ($action -eq 'adjust') { $request = @{ action = 'adjust'; flow = $wanted; delta = $count } }
  if ($action -eq 'planone') { $request = @{ action = 'plan'; mode = 'one'; flow = $wanted; minutes = $count } }
  if ($action -eq 'planeach') { $request = @{ action = 'plan'; mode = 'each'; minutes = $count } }
  if ($action -eq 'planstop') { $request = @{ action = 'plan_stop' } }
  if ($action -eq 'whendone') { $request = @{ action = 'when_done'; then = $(if ($count -eq 1) { 'shutdown' } elseif ($count -eq 2) { 'sleep' } else { '' }) } }
  if ($action -eq 'stopall') { $request = @{ action = 'stop_all' } }
  $answer = Ask $request 8
  if (-not $answer) { 'ERR comfybox did not answer'; exit 3 }
  if ($answer['state']) { Box-Line $answer['state'] }
  if ($answer['ok']) { "OK $action"; exit 0 }
  'ERR ' + $answer['error']; exit 1
} catch {
  'ERR ' + ($_.Exception.Message -replace '\s+', ' '); exit 1
}
