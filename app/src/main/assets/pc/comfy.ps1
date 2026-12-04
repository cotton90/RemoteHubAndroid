$ProgressPreference = 'SilentlyContinue'
# Watches ComfyBox / ComfyUI and prints lines while the SSH connection stays open.
# Every two seconds:
#   COMFY|server up 0/1|running|pending|now|started|last finished|last seconds|average seconds|made since ComfyBox started
# (times are unix seconds on this PC's clock; 0 = unknown)
# "running/pending" come from ComfyUI's own queue. A job counts as finished when ComfyUI's history shows a
# new successful entry. The average comes from ComfyBox's generate-log.jsonl.
# Each time, ComfyBox itself is also asked for its state through a request file in ComfSave\remote
# (see comfy-do.ps1), and what it says is passed on when it differs from the last time:
#   BOX|0 not running, 1 answered, 2 running but silent|comfyui state|flows|plan until|plan mode|percent|done|when done (empty, sleep or shutdown)
#   flows: id,name,average seconds,live 0/1,wanted,queued,asked,got,running 0/1;...
# Stop when the SSH connection that started this script goes away. (Writing to a closed connection does
# not raise an error here, so watch the processes above us instead: cmd.exe and the sshd session.)
$ancestors = @(); $p = $PID
for ($i = 0; $i -lt 3; $i++) {
  $pp = (Get-CimInstance Win32_Process -Filter "ProcessId=$p" -ErrorAction SilentlyContinue).ParentProcessId
  if (-not $pp) { break }
  $ancestors += $pp; $p = $pp
}
function Test-Connected { foreach ($a in $ancestors) { if (-not (Get-Process -Id $a -ErrorAction SilentlyContinue)) { return $false } }; return $true }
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
$exe = '__COMFYBOX_EXE__'
$save = Join-Path (Split-Path $exe) 'ComfSave'
$dir = Join-Path $save 'remote'
$log = Join-Path $save 'generate-log.jsonl'
$url = 'http://127.0.0.1:8188'
try { $u = (Get-Content (Join-Path $save 'settings.json') -Raw -Encoding UTF8 | ConvertFrom-Json).url; if ($u) { $url = $u.TrimEnd('/') } } catch { }
function Now { [int64]([DateTime]::UtcNow - [datetime]'1970-01-01').TotalSeconds }
function Box-Running { [bool](Get-Process -Name ([IO.Path]::GetFileNameWithoutExtension($exe)) -ErrorAction SilentlyContinue) }
# ComfyBox's own state ($null when it does not answer within two seconds).
function Ask-State {
  if (-not (Test-Path $dir)) { return $null }
  $id = [guid]::NewGuid().ToString('N')
  $req = Join-Path $dir "$id.req.json"; $ans = Join-Path $dir "$id.ans.json"; $tmp = Join-Path $dir "$id.tmp"
  try {
    [IO.File]::WriteAllText($tmp, '{"action":"status"}', (New-Object Text.UTF8Encoding $false))
    Rename-Item -LiteralPath $tmp -NewName "$id.req.json"
    for ($i = 0; $i -lt 10; $i++) {
      Start-Sleep -Milliseconds 200
      if (Test-Path -LiteralPath $ans) {
        try {
          $text = [IO.File]::ReadAllText($ans, [Text.Encoding]::UTF8)
          Remove-Item -LiteralPath $ans -ErrorAction SilentlyContinue
          return $ser.DeserializeObject($text)['state']
        } catch { }
      }
    }
  } catch { }
  Remove-Item -LiteralPath $req, $tmp -ErrorAction SilentlyContinue
  return $null
}
$lastLen = -1; $lastTime = 0; $lastSec = 0; $avg = 0; $started = 0; $wasRunning = 0
$made = 0; $madeKey = ''
$lastJob = ''; $historySeen = $false; $boxLine = ''; $boxAt = 0; $tick = 0; $queueKey = ''
while (Test-Connected) {
  $up = 0; $run = 0; $pend = 0
  try {
    $q = Invoke-RestMethod -Uri "$url/queue" -TimeoutSec 3
    $up = 1; $run = @($q.queue_running).Count; $pend = @($q.queue_pending).Count
  } catch { }
  # Did a job just finish? ComfyUI's newest history entry changes when one does.
  # (Looked at when the queue changed, and otherwise every third time.)
  $finishedNow = $false
  $tick++
  $changed = ("$run/$pend" -ne $queueKey); $queueKey = "$run/$pend"
  if ($up -eq 1 -and ($changed -or -not $historySeen -or $tick % 3 -eq 0)) {
    try {
      $h = $ser.DeserializeObject((Invoke-WebRequest -Uri "$url/history?max_items=1" -UseBasicParsing -TimeoutSec 5).Content)
      $job = ''; $entry = $null
      if ($h -and $h.Count -gt 0) { $job = [string]@($h.Keys)[-1]; $entry = $h[$job] }
      if ($historySeen -and $job -and $job -ne $lastJob -and $entry['status'] -and $entry['status']['status_str'] -eq 'success') {
        $finishedNow = $true
        $t = Now
        $lastSec = $(if ($started -gt 0) { [int]($t - $started) } else { 0 })
        $lastTime = $t
      }
      $historySeen = $true; $lastJob = $job
    } catch { }
  } elseif ($up -ne 1) { $historySeen = $false }
  try {
    $len = (Get-Item $log -ErrorAction Stop).Length
    if ($len -ne $lastLen) {
      $rows = @(Get-Content $log -Tail 8 -Encoding UTF8 | Where-Object { $_.Trim() } | ForEach-Object { try { $_ | ConvertFrom-Json } catch { } })
      if ($rows.Count -gt 0) {
        # Before anything has finished while we watch, show ComfyBox's last recorded job.
        if ($lastLen -lt 0) { $lastTime = [int64]$rows[-1].time; $lastSec = [int]$rows[-1].seconds }
        $avg = [int](($rows | Measure-Object seconds -Average).Average)
      }
      $lastLen = $len
    }
  } catch { }
  # How many results ComfyBox has recorded since it was started (counted again when its record or ComfyBox changes).
  try {
    $box = @(Get-Process -Name ([IO.Path]::GetFileNameWithoutExtension($exe)) -ErrorAction SilentlyContinue | Sort-Object StartTime)
    $key = "$lastLen/" + $(if ($box.Count) { $box[0].Id } else { 0 })
    if ($key -ne $madeKey) {
      $madeKey = $key; $made = 0
      if ($box.Count) {
        $since = ([DateTimeOffset]$box[0].StartTime).ToUnixTimeSeconds()
        foreach ($row in @(Get-Content $log -Encoding UTF8 -ErrorAction SilentlyContinue)) {
          if (-not $row.Trim()) { continue }
          try { $r = $ser.DeserializeObject($row); if ([double]$r['time'] -ge $since -and @($r['files']).Count -gt 0) { $made += @($r['files']).Count } } catch { }
        }
      }
    }
  } catch { }
  # When did the job that is running now start? Right after the previous one finished, or when we first saw it.
  if ($run -gt 0) {
    if ($finishedNow) { $started = $lastTime }
    elseif ($wasRunning -eq 0) { $started = Now }
  } else { $started = 0 }
  $wasRunning = $run
  try {
    [Console]::Out.WriteLine("COMFY|$up|$run|$pend|$(Now)|$started|$lastTime|$lastSec|$avg|$made")
    # ComfyBox's own view, passed on when it changed (and at least every 20 seconds).
    $line = 'BOX|0||'
    if (Box-Running) {
      $state = Ask-State
      if ($state) { $line = Box-Line $state } else { $line = 'BOX|2||' }
    }
    if ($line -ne $boxLine -or (Now) - $boxAt -ge 20) {
      $boxLine = $line; $boxAt = Now
      [Console]::Out.WriteLine($line)
    }
    [Console]::Out.Flush()
  } catch { break }   # the connection is gone: stop
  Start-Sleep -Seconds 2
}
