# M-BASIC

## Job
application mini7, component mini7, stack Java, build tool Maven, Java 11, cloud AWS, platform linux

## Analysis summary
rulesFound: 8 rules, 20 blockers

## Rules
- cr-java-0061 | Hard-coded File Paths | file-system-&-local-storage-dependencies | critical | Replace hard-coded file paths with Amazon S3 object storage | Eliminate absolute file system dependencies by replacing all file path-based read/write operations with Amazon S3 using AWS SDK for Java v2. | detail: see analysis-report.json (remediationDetail)
- cr-java-0063 | Java.io.File Usage for Data Storage | file-system-&-local-storage-dependencies | critical | Migrate java.io.File operations to Amazon S3 using AWS SDK for Java v2 | Replace all java.io.File-based persistent storage operations with Amazon S3 client calls to achieve cloud-native, durable, and scalable storage without host-level file system dependencies. | detail: see analysis-report.json (remediationDetail)
- cr-java-0069 | Hard-coded Database Credentials | configuration-management | critical | Replace hard-coded database credentials with AWS Secrets Manager | Eliminate hard-coded database credentials by migrating to AWS Secrets Manager for centralized, encrypted secret storage with automatic rotation support. | detail: see analysis-report.json (remediationDetail)
- cr-java-0070 | Properties Files in Classpath | configuration-management | low | Replace classpath properties files with AWS Systems Manager Parameter Store | Externalize application configuration from classpath-bundled properties files to AWS Systems Manager Parameter Store, enabling runtime configuration changes without redeployment. | detail: see analysis-report.json (remediationDetail)
- cr-java-0073 | Direct JDBC Connections | database-&-persistence | high | Replace raw JDBC with HikariCP connection pool and RDS Proxy | Eliminate manual connection management by implementing HikariCP connection pooling library combined with Amazon RDS Proxy for optimized database connections in cloud environments. | detail: see analysis-report.json (remediationDetail)
- cr-java-0077 | Hard-coded Ports | networking-&-communication | critical | Replace hard-coded ports with AWS Parameter Store and environment variable injection | Eliminate hard-coded port numbers by externalizing port configuration to AWS Systems Manager Parameter Store and injecting values at runtime through environment variables in ECS, EKS, or Elastic Beanstalk. | detail: see analysis-report.json (remediationDetail)
- cr-java-0097 | Missing Connection Timeouts | resource-management | high | Configure connection timeouts for AWS SDK clients and HTTP libraries | Add explicit connection, socket, and API call timeouts to all AWS SDK clients (S3, DynamoDB, SQS) and HTTP libraries (Apache HttpClient, OkHttp, RestTemplate) to prevent indefinite hangs and resource exhaustion. | detail: see analysis-report.json (remediationDetail)
- cr-java-0113 | Lack of Externalized Secrets | configuration-management | critical | Migrate hardcoded secrets to AWS Secrets Manager with automatic rotation | Replace embedded credentials, API keys, and encryption keys with AWS Secrets Manager, enabling centralized secret management, automatic rotation, and audit logging while eliminating security vulnerabilities from source code. | detail: see analysis-report.json (remediationDetail)

## Blockers
- blocker-1 | cr-java-0061 | src/main/java/com/test/MiniApp.java | 44-44 | fixed
- blocker-2 | cr-java-0061 | src/main/java/com/test/MiniApp.java | 60-60 | fixed
- blocker-3 | cr-java-0061 | src/main/java/com/test/MiniApp.java | 65-65 | fixed
- blocker-4 | cr-java-0063 | src/main/java/com/test/MiniApp.java | 44-44 | fixed
- blocker-5 | cr-java-0063 | src/main/java/com/test/MiniApp.java | 60-60 | fixed
- blocker-6 | cr-java-0063 | src/main/java/com/test/MiniApp.java | 62-62 | fixed
- blocker-7 | cr-java-0063 | src/main/java/com/test/MiniApp.java | 65-65 | fixed
- blocker-8 | cr-java-0069 | src/main/java/com/test/DatabaseService.java | 17-17 | fixed
- blocker-9 | cr-java-0069 | src/main/java/com/test/DatabaseService.java | 18-18 | fixed
- blocker-10 | cr-java-0069 | src/main/java/com/test/DatabaseService.java | 19-19 | fixed
- blocker-11 | cr-java-0077 | src/main/java/com/test/DatabaseService.java | 17-17 | fixed
- blocker-12 | cr-java-0077 | src/main/java/com/test/DatabaseService.java | 23-23 | fixed
- blocker-13 | cr-java-0077 | src/main/java/com/test/DatabaseService.java | 59-59 | fixed
- blocker-14 | cr-java-0077 | src/main/java/com/test/MiniApp.java | 15-15 | fixed
- blocker-15 | cr-java-0077 | src/main/java/com/test/MiniApp.java | 79-79 | fixed
- blocker-16 | cr-java-0113 | src/main/java/com/test/DatabaseService.java | 19-19 | fixed
- blocker-17 | cr-java-0073 | src/main/java/com/test/DatabaseService.java | 17-17 | fixed
- blocker-18 | cr-java-0073 | src/main/java/com/test/DatabaseService.java | 39-39 | fixed
- blocker-19 | cr-java-0097 | src/main/java/com/test/DatabaseService.java | 39-39 | fixed
- blocker-20 | cr-java-0070 | src/main/java/com/test/MiniApp.java | 46-46 | fixed

## Transformation summary
blockerTypes 8, totalRulesProcessed 8, totalViolations 20, violationsResolved 20, violationsFailed 0, filesModified 5 (M-BASIC.md included... see Files changed), successRate 100

Moved the Java 11 code to AWS: config and log files to S3, properties to Parameter Store, database credentials to Secrets Manager, the JDBC connection to a HikariCP pool with millisecond timeouts, and ports and database host to environment settings. The code compiles and mvn verify passes (the project has no tests); nothing was run against AWS or a database, not run here. Leftover plaintext secrets not changed (no blocker names them): src/main/resources/application.properties lines 11, 19, 25, 29, 38, 40, 41, 46, 52 hold passwords, keys and tokens (values not repeated); the file stays on the classpath as it was. DatabaseService REDIS_HOST, EXTERNAL_API_URL and PAYMENT_SERVICE_URL literals are not blockers and are unchanged.

## Changes made
- src/main/java/com/test/MiniApp.java: blocker-1, cr-java-0061 Hard-coded File Paths, line 44: new File("/opt/app/config/app.properties") replaced by an S3 HeadObject/GetObject on bucket APP_S3_BUCKET, key CONFIG_S3_KEY (default config/app.properties); S3Client built lazily inside the old try; rules 0061 and 0063 met on this line, same S3 fix applied once
- src/main/java/com/test/MiniApp.java: blocker-2, cr-java-0061 Hard-coded File Paths, line 60: new File("/var/log") directory check/mkdirs removed; the log is an S3 object (bucket APP_S3_BUCKET, key LOG_S3_KEY, default logs/mini-app.log), no local directory is needed
- src/main/java/com/test/MiniApp.java: blocker-3, cr-java-0061 Hard-coded File Paths, line 65: new File(LOG_FILE_PATH) and createNewFile replaced by S3 HeadObject and an empty PutObject when the log object is missing; unset bucket gives the old IOException path ('Failed to initialize logging')
- src/main/java/com/test/MiniApp.java: blocker-4, cr-java-0063 Java.io.File Usage for Data Storage, line 44: same S3 read as blocker-1 (rules 0061 and 0063 met on the line; one S3 fix)
- src/main/java/com/test/MiniApp.java: blocker-5, cr-java-0063 Java.io.File Usage for Data Storage, line 60: same fix as blocker-2 (java.io.File logDir removed, S3 object used)
- src/main/java/com/test/MiniApp.java: blocker-6, cr-java-0063 Java.io.File Usage for Data Storage, line 62: logDir.mkdirs() removed with the local directory; S3 needs no directory
- src/main/java/com/test/MiniApp.java: blocker-7, cr-java-0063 Java.io.File Usage for Data Storage, line 65: same fix as blocker-3 (S3 head/put instead of File.exists/createNewFile)
- src/main/java/com/test/MiniApp.java: blocker-14, cr-java-0077 Hard-coded Ports, line 15: SERVER_PORT read from environment variable PORT with default 8080 (int, same name); invalid value falls back to 8080
- src/main/java/com/test/MiniApp.java: blocker-15, cr-java-0077 Hard-coded Ports, line 79: new ServerSocket(SERVER_PORT) now binds the PORT-configured SERVER_PORT of blocker-14 (default 8080)
- src/main/java/com/test/MiniApp.java: blocker-20, cr-java-0070 Properties Files in Classpath, line 46: Properties are now loaded from AWS Systems Manager Parameter Store (SsmClient getParametersByPath, recursive, with decryption) under APP_PARAMETER_PATH, lazily inside the old try; unset path loads nothing as before
- src/main/java/com/test/DatabaseService.java: blocker-8, cr-java-0069 Hard-coded Database Credentials, line 17: JDBC URL no longer carries credentials and is built from DB_HOST, DB_PORT, DB_NAME; credentials come from Secrets Manager (see blocker-10); rules 0069, 0077 and 0073 met on this line, applied secret store first, then configuration keys, then the pool
- src/main/java/com/test/DatabaseService.java: blocker-9, cr-java-0069 Hard-coded Database Credentials, line 18: DB_USERNAME literal removed; username read from the Secrets Manager secret named by DB_SECRET_NAME (JSON key username), lazily inside the connect() try
- src/main/java/com/test/DatabaseService.java: blocker-10, cr-java-0069 Hard-coded Database Credentials, line 19: DB_PASSWORD literal removed; password read from the Secrets Manager secret named by DB_SECRET_NAME (JSON key password) with SecretsManagerClient.create-style default chain, built on first use inside the old try; SdkException caught beside SQLException; unset name gives SQLException like a failed login
- src/main/java/com/test/DatabaseService.java: blocker-11, cr-java-0077 Hard-coded Ports, line 17: the port inside the JDBC URL is the DB_PORT setting (default 3306), the URL stays built from DB_HOST, DB_PORT, DB_NAME
- src/main/java/com/test/DatabaseService.java: blocker-12, cr-java-0077 Hard-coded Ports, line 23: REDIS_PORT now read from environment variable REDIS_PORT with default 6379 (int, same name), invalid value falls back to 6379
- src/main/java/com/test/DatabaseService.java: blocker-13, cr-java-0077 Hard-coded Ports, line 59: the line only prints REDIS_PORT; fixed by the REDIS_PORT setting of blocker-12
- src/main/java/com/test/DatabaseService.java: blocker-16, cr-java-0113 Lack of Externalized Secrets, line 19: same Secrets Manager fix as blocker-10 (rules 0069 and 0113 met on the line; one secret-store fix); no password remains in the Java file
- src/main/java/com/test/DatabaseService.java: blocker-17, cr-java-0073 Direct JDBC Connections, line 17: the URL is now the HikariCP jdbcUrl (HikariDataSource built lazily in connect(), initializationFailTimeout -1, max pool 20); RDS Proxy is used by pointing DB_HOST at the proxy endpoint
- src/main/java/com/test/DatabaseService.java: blocker-18, cr-java-0073 Direct JDBC Connections, line 39: DriverManager.getConnection replaced by HikariDataSource.getConnection; connection field, executeQuery and disconnect keep their behaviour; disconnect also closes the pool
- src/main/java/com/test/DatabaseService.java: blocker-19, cr-java-0097 Missing Connection Timeouts, line 39: pool gets connectTimeout 5000 ms and socketTimeout 30000 ms data-source properties and connectionTimeout 5000 ms, as named millisecond constants; the Secrets Manager client has apiCallTimeout/apiCallAttemptTimeout; the new S3 and SSM clients in MiniApp have the same kind of timeouts
- pom.xml: serves blockers 1-7 (s3), 8-10 and 16 (secretsmanager), 20 (ssm), and 17-19 (HikariCP 7.1.0): software.amazon.awssdk bom 2.61.9 imported in dependencyManagement plus s3, secretsmanager and ssm; versions from the Maven Central metadata lookup (<latest>2.61.9</latest> for the bom, <latest>7.1.0</latest> for HikariCP) printed in this job
- src/main/resources/logback.xml: new logging configuration protecting blockers 1-7, 8-10, 16 and 20 (the AWS SDK clients): software.amazon.awssdk, software.amazon.awssdk.request, org.apache.http.wire and org.apache.http.headers at WARN, root INFO, com.zaxxer.hikari INFO

## Changes not made
None.

## Files changed
- pom.xml
- src/main/java/com/test/DatabaseService.java
- src/main/java/com/test/MiniApp.java
- src/main/resources/logback.xml
- M-BASIC.md

## Build and tests
mvn clean test-compile compiled; mvn verify succeeded (no tests in the project). Nothing was run against AWS, S3, Parameter Store, Secrets Manager or a database: not run here.

## Deployment settings
Cloud AWS, platform linux.
- PORT (default 8080): listen port
- DB_HOST (default localhost), DB_PORT (default 3306), DB_NAME (default mini_app_db): database address; point DB_HOST at the RDS Proxy endpoint
- DB_SECRET_NAME: Secrets Manager secret (JSON with username and password), no default
- REDIS_PORT (default 6379)
- APP_S3_BUCKET (no default), CONFIG_S3_KEY (default config/app.properties), LOG_S3_KEY (default logs/mini-app.log)
- APP_PARAMETER_PATH: Parameter Store path read recursively with decryption, no default
- AWS_REGION and the SDK default credential chain (instance/task role)
- IAM: secretsmanager:GetSecretValue on the DB secret, ssm:GetParametersByPath on the path (and kms:Decrypt), s3:GetObject, s3:PutObject, s3:ListBucket (head) on the bucket
- Leftover plaintext secrets, not changed: src/main/resources/application.properties lines 11, 19, 25, 29, 38, 40, 41, 46, 52 (values not repeated)

## After cloud readiness
Create the secret, the S3 bucket and the parameters; set the variables above. Consider removing the secrets left in application.properties.
