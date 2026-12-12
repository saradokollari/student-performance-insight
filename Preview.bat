@echo off
cd /d "%~dp0"
javac -encoding UTF-8 -d out code\*.java tests\Preview.java tests\ScreenTest.java tests\TrainingWorkflowTest.java tests\DatasetManagerTest.java
if errorlevel 1 goto failed
for %%T in (DatasetManagerTest TrainingWorkflowTest ScreenTest Preview) do (
    java -cp out %%T
    if errorlevel 1 goto failed
)
exit /b 0
:failed
echo Check failed. Read the message above.
pause
exit /b 1
