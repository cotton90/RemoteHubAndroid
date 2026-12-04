# Streams PC lock, lighting and physical-display state independently of app shortcuts.
# Sends changes and a 20-second heartbeat; unknown screen/display states are omitted.
# SCREEN|1 locked, LIGHTS|1 dark, DISPLAY|0 monitors off (each value is 0 or 1).
$ProgressPreference = 'SilentlyContinue'
# A closed SSH output pipe may not throw, so also watch the cmd.exe/sshd ancestors.
$ancestors = @(); $p = $PID
for ($i = 0; $i -lt 3; $i++) {
  $pp = (Get-CimInstance Win32_Process -Filter "ProcessId=$p" -ErrorAction SilentlyContinue).ParentProcessId
  if (-not $pp) { break }
  $ancestors += $pp; $p = $pp
}
function Test-Connected {
  if ($ancestors.Count -eq 0) { return $false }
  foreach ($a in $ancestors) { if (-not (Get-Process -Id $a -ErrorAction SilentlyContinue)) { return $false } }
  return $true
}
try { Add-Type -Namespace RemoteHub -Name Wts -MemberDefinition '[DllImport("kernel32.dll")] public static extern uint WTSGetActiveConsoleSessionId();' -ErrorAction Stop } catch { }
function Screen-Locked {
  try {
    $console = [int][RemoteHub.Wts]::WTSGetActiveConsoleSessionId()
    $desktops = @(Get-Process explorer -ErrorAction SilentlyContinue | ForEach-Object { $_.SessionId })
    if ($desktops -notcontains $console) { return 1 }
    if (Get-Process LogonUI -ErrorAction SilentlyContinue | Where-Object { $_.SessionId -eq $console }) { return 1 }
    return 0
  } catch { return -1 }
}
try {
Add-Type -ErrorAction Stop -TypeDefinition @"
using System; using System.Runtime.InteropServices;
public static class RHDisplay {
  public delegate uint Cb(IntPtr ctx, uint type, IntPtr setting);
  [StructLayout(LayoutKind.Sequential)] public struct P { public Cb Callback; public IntPtr Context; }
  [DllImport("powrprof.dll")] static extern uint PowerSettingRegisterNotification(ref Guid g, uint flags, ref P p, out IntPtr h);
  [DllImport("powrprof.dll")] static extern uint PowerSettingUnregisterNotification(IntPtr h);
  public static volatile int State = -1;
  static Cb keep;
  static IntPtr subscription;
  static uint On(IntPtr ctx, uint type, IntPtr setting) {
    if (setting != IntPtr.Zero && Marshal.ReadInt32(setting, 16) >= 4) {
      int state = Marshal.ReadInt32(setting, 20);
      State = state >= 0 && state <= 2 ? state : -1;
    }
    return 0;
  }
  public static uint Watch() {
    Guid g = new Guid("6FE69556-704A-47A0-8F24-C28D936FDA47");
    keep = new Cb(On); P p = new P(); p.Callback = keep; IntPtr h;
    uint result = PowerSettingRegisterNotification(ref g, 2, ref p, out h);
    if (result == 0) subscription = h;
    else State = -1;
    return result;
  }
  public static void Stop() {
    if (subscription != IntPtr.Zero && PowerSettingUnregisterNotification(subscription) == 0) subscription = IntPtr.Zero;
    State = -1;
  }
}
"@
} catch { }
$displayReady = $false
function Display-On {
  if (-not $displayReady) { return -1 }
  try { $s = [RHDisplay]::State; if ($s -lt 0) { return -1 }; if ($s -eq 0) { return 0 } else { return 1 } } catch { return -1 }
}
# A command recorded before the last boot no longer describes the lights.
$bootTime = (Get-CimInstance Win32_OperatingSystem).LastBootUpTime
function Lights-Dark {
  try {
    $f = Get-Item "$env:ProgramData\RemoteHub\lights.state" -ErrorAction Stop
    if ($f.LastWriteTime -lt $bootTime) { return 0 }
    if ((Get-Content $f.FullName -TotalCount 1).Trim() -eq 'off') { return 1 } else { return 0 }
  } catch { return 0 }
}
$last = @{}; $sentAt = @{}; $clock = [Diagnostics.Stopwatch]::StartNew()
try {
  try { $displayReady = [RHDisplay]::Watch() -eq 0 } catch { }
  while (Test-Connected) {
    $values = @{ SCREEN = (Screen-Locked); LIGHTS = (Lights-Dark); DISPLAY = (Display-On) }
    $now = $clock.Elapsed.TotalSeconds; $wrote = $false
    try {
      foreach ($kind in @('SCREEN', 'LIGHTS', 'DISPLAY')) {
        $value = $values[$kind]
        if ($value -notin @(0, 1)) { [void]$last.Remove($kind); continue }
        if (-not $last.ContainsKey($kind) -or $value -ne $last[$kind] -or $now - $sentAt[$kind] -ge 20) {
          [Console]::Out.WriteLine("$kind|$value")
          $last[$kind] = $value; $sentAt[$kind] = $now; $wrote = $true
        }
      }
      if ($wrote) { [Console]::Out.Flush() }
    } catch { break }
    Start-Sleep -Seconds 2
  }
} finally { try { [RHDisplay]::Stop() } catch { } }
