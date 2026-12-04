$ProgressPreference = 'SilentlyContinue'
# Prints one line of PC status every 3 seconds for as long as the SSH connection stays open:
#   STAT|cpu %|ram used MB|ram total MB||boot time (unix seconds, UTC)
# The graphics card is deliberately not read here: asking it (nvidia-smi) wakes a sleeping card and makes its
# fan rev, so RemoteHub only reads it when the user presses "measure". The empty field keeps the old layout.
# The counters are opened once and reused, so the loop itself costs almost nothing.
# Stop when the SSH connection that started this script goes away. (Writing to a closed connection does
# not raise an error here, so watch the processes above us instead: cmd.exe and the sshd session.)
$ancestors = @(); $p = $PID
for ($i = 0; $i -lt 3; $i++) {
  $pp = (Get-CimInstance Win32_Process -Filter "ProcessId=$p" -ErrorAction SilentlyContinue).ParentProcessId
  if (-not $pp) { break }
  $ancestors += $pp; $p = $pp
}
function Test-Connected { foreach ($a in $ancestors) { if (-not (Get-Process -Id $a -ErrorAction SilentlyContinue)) { return $false } }; return $true }
$cpu = New-Object System.Diagnostics.PerformanceCounter('Processor Information', '% Processor Utility', '_Total')
$mem = New-Object System.Diagnostics.PerformanceCounter('Memory', 'Available MBytes')
$total = [math]::Round((Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory / 1MB)
$boot = [int64]((Get-CimInstance Win32_OperatingSystem).LastBootUpTime.ToUniversalTime() - [datetime]'1970-01-01').TotalSeconds
[void]$cpu.NextValue()
while (Test-Connected) {
  Start-Sleep -Seconds 3
  try {
    $c = [math]::Max(0, [math]::Min(100, [math]::Round($cpu.NextValue())))
    $used = $total - [math]::Round($mem.NextValue())
    [Console]::Out.WriteLine("STAT|$c|$used|$total||$boot")
    [Console]::Out.Flush()
  } catch { break }   # the connection is gone: stop instead of running on unseen
}
