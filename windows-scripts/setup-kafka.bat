@echo off
set KAFKA_HOME=D:\Softwares\kafka_3.6.0\kafka_3.6.0
if not exist "%KAFKA_HOME%" (
    echo ERROR: Kafka not found at %KAFKA_HOME%
    echo 1. Download kafka_3.6.0.tgz from kafka.apache.org
    echo 2. Extract to C:\kafka\
    echo 3. Re-run this script
    pause
    exit /b 1
)
cd /d %KAFKA_HOME%
echo Generating cluster ID...
for /f %%i in ('bin\windows\kafka-storage.bat random-uuid') do set CLUSTER_ID=%%i
echo Cluster ID: %CLUSTER_ID%
echo Formatting Kafka storage (KRaft - no Zookeeper)...
bin\windows\kafka-storage.bat format -t %CLUSTER_ID% -c config\kraft\server.properties
echo.
echo Done! Now run start-kafka.bat
pause
