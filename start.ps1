#!/usr/bin/env pwsh
#Requires -Version 7
<#
.SYNOPSIS
Runs the application from the sources with one command: http://localhost:3000
Only Docker is needed. The work is done by infrastructure/start.ps1. Keep the commands in line with start.sh.
The demo with sample data is separate: ./showcase/start.ps1
.EXAMPLE
./start.ps1
.EXAMPLE
./start.ps1 -Seed
.EXAMPLE
./start.ps1 -Telemetry
.EXAMPLE
./start.ps1 -Stop
#>
[CmdletBinding(DefaultParameterSetName = 'Dev')]
param(
    # Add sample data to the running application. Data that is already there does not change.
    [Parameter(ParameterSetName = 'Seed', Mandatory)][switch]$Seed,
    # REPLACE the whole database with a large made-up one. All data in it is lost.
    [Parameter(ParameterSetName = 'Perf', Mandatory)][switch]$Perf,
    # Alone or with -Perf: also show traces and metrics of the API in a panel.
    [Parameter(ParameterSetName = 'Dev')][Parameter(ParameterSetName = 'Perf')][switch]$Telemetry,
    # Show the containers.
    [Parameter(ParameterSetName = 'Status', Mandatory)][switch]$Status,
    # Follow the logs.
    [Parameter(ParameterSetName = 'Logs', Mandatory)][switch]$Logs,
    # Stop everything. The data stays.
    [Parameter(ParameterSetName = 'Stop', Mandatory)][switch]$Stop,
    # Remove the containers together with ALL data.
    [Parameter(ParameterSetName = 'Clean', Mandatory)][switch]$Clean
)

$ErrorActionPreference = 'Stop'
$infrastructure = Join-Path $PSScriptRoot 'infrastructure'
$start = Join-Path $infrastructure 'start.ps1'

if (-not (Test-Path (Join-Path $infrastructure '.env'))) {
    & $start -InitEnv
}
if ($PSCmdlet.ParameterSetName -eq 'Dev') {
    & $start -Dev @PSBoundParameters
}
else {
    & $start @PSBoundParameters
}
exit $LASTEXITCODE
