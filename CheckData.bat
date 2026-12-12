@echo off
cd /d "%~dp0"
javac -d out code\Category.java code\Profile.java code\StudentRecord.java code\TrainingExample.java code\PreprocessingRules.java code\TrainingSplit.java code\DatasetManager.java tests\DatasetManagerTest.java
if errorlevel 1 goto failed
java -cp out DatasetManager
if errorlevel 1 goto failed
java -cp out DatasetManagerTest
if errorlevel 1 goto failed
echo All data checks passed.
pause
exit /b 0
:failed
echo Check failed. See the message above.
pause
exit /b 1
