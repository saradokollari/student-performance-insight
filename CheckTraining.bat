@echo off
cd /d "%~dp0"
javac -d out -sourcepath code tests\TrainingWorkflowTest.java
if errorlevel 1 goto failed
java -cp out TrainingWorkflowTest
if errorlevel 1 goto failed
pause
exit /b 0
:failed
echo Check failed. See above.
pause
exit /b 1
