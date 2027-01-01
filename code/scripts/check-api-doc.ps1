param(
  [Parameter(ValueFromRemainingArguments = $true)]
  [string[]]$ExtraArgs
)
$ErrorActionPreference = "Stop"
$script = Join-Path $PSScriptRoot "ci/check-api-doc.mjs"
if ($ExtraArgs) { & node $script @ExtraArgs } else { & node $script }
exit $LASTEXITCODE