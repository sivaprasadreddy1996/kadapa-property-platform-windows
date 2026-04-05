@echo off
set KAFKA_HOME=D:\Softwares\kafka_3.6.0\kafka_3.6.0
if not exist "%KAFKA_HOME%" (
    echo ERROR: Kafka not found at %KAFKA_HOME%
    echo Run setup-kafka.bat first
    pause
    exit /b 1
)
echo Starting Kafka on port 9092...
echo Keep this window open while using the platform.
cd /d %KAFKA_HOME%
bin\windows\kafka-server-start.bat config\kraft\server.properties
