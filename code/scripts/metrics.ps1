param(
  [Parameter(ValueFromRemainingArguments = $true)]
  [string[]]$ExtraArgs
)
$ErrorActionPreference = "Stop"
$script = Join-Path $PSScriptRoot "metrics.mjs"
if ($ExtraArgs) { & node $script @ExtraArgs } else { & node $script }
exit $LASTEXITCODE