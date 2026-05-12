@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF)
@REM Maven Wrapper startup batch script
@REM ----------------------------------------------------------------------------

@IF "%__MVNW_ARG0__%"=="" SET __MVNW_ARG0__=%~dpnx0
@SET __MVNW_CMD__=
@SET __MVNW_ERROR__=
@SET __MVNW_PSMODULEP_SAVE__=%PSModulePath%
@SET PSModulePath=
@FOR /F "usebackq tokens=1* delims==" %%A IN (`powershell -noprofile "& {$scriptDir='%~dp0teleType'; $script='%__MVNW_ARG0__%'; $java='java'; foreach($key in @('JAVA_HOME','M2_HOME','MAVEN_HOME')){$val=[Environment]::GetEnvironmentVariable($key); if($val){break}}; if(-not $val){$val=(Get-Command $java -ErrorAction SilentlyContinue).Source}; if($val){$java=Join-Path (Join-Path $val 'bin') 'java'}; $distributionUrl=(Get-Content (Join-Path '%~dp0' '.mvn\wrapper\maven-wrapper.properties') | Where-Object {$_ -match '^distributionUrl='} | ForEach-Object {$_ -replace 'distributionUrl=',''}); $wrapperJar=Join-Path '%~dp0' '.mvn\wrapper\maven-wrapper.jar'; if(Test-Path $wrapperJar){Write-Output \"MVNW_CMD=$java -classpath $wrapperJar org.apache.maven.wrapper.MavenWrapperMain\"} else {Write-Output \"MVNW_CMD=$java -Dmaven.multiModuleProjectDirectory='%~dp0' -classpath $wrapperJar org.apache.maven.wrapper.MavenWrapperMain\"}}"`) DO @IF NOT "%%A"=="" @SET "%%A=%%B"
@SET PSModulePath=%__MVNW_PSMODULEP_SAVE__%

@REM Fallback: use IntelliJ bundled Maven directly
@IF NOT EXIST "%~dp0.mvn\wrapper\maven-wrapper.jar" (
    @SET "JAVA_HOME=C:\Program Files\JetBrains\IntelliJ IDEA 2025.3.2\jbr"
    @SET "PATH=%JAVA_HOME%\bin;%PATH%"
    "C:\Program Files\JetBrains\IntelliJ IDEA 2025.3.2\plugins\maven\lib\maven3\bin\mvn.cmd" %*
    @GOTO :EOF
)

%__MVNW_CMD__% %*
IF ERRORLEVEL 1 GOTO error
GOTO :EOF

:error
@ECHO.
@ECHO Error running Maven Wrapper.
@ECHO Falling back to IntelliJ bundled Maven...
@SET "JAVA_HOME=C:\Program Files\JetBrains\IntelliJ IDEA 2025.3.2\jbr"
@SET "PATH=%JAVA_HOME%\bin;%PATH%"
"C:\Program Files\JetBrains\IntelliJ IDEA 2025.3.2\plugins\maven\lib\maven3\bin\mvn.cmd" %*
