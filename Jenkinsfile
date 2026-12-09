pipeline {

    agent any

    options {
        timestamps()
        skipDefaultCheckout(true)
        // Hentikan stage berikutnya jika publisher menandai build UNSTABLE/FAILURE di tengah jalan
        skipStagesAfterUnstable()
    }

    environment {
        MAVEN_OPTS = '-Xmx2g'
        JAVA_TOOL_OPTIONS = '-Dfile.encoding=UTF-8'
        // Cache Maven bersama di volume Jenkins agar persist antar build/job
        MAVEN_LOCAL_REPO = '/var/jenkins_home/.m2/repository'
    }

    stages {

        // ============================================================
        // CHECKOUT
        // ============================================================
        stage('Checkout') {
            agent {
                docker {
                    image 'alpine:3.21'
                    reuseNode true
                }
            }

            steps {
                checkout scm
            }
        }

        // ============================================================
        // BUILD & TEST (Maven + JaCoCo 100%)
        // ============================================================
        stage('Build & Test') {
            agent {
                docker {
                    image 'eclipse-temurin:25-jdk'
                    reuseNode true
                    args '-u root -v /var/jenkins_home/.m2:/var/jenkins_home/.m2'
                }
            }

            steps {
                sh '''
                    set -e

                    echo "=== Java Runtime ==="
                    java -version

                    chmod +x mvnw
                    mkdir -p "$MAVEN_LOCAL_REPO"

                    if [ ! -f .env ]; then
                        cp .env.example .env
                    fi

                    echo "=== Maven Clean Verify (JaCoCo 100%) ==="
                    # verify = test + jacoco:check (instruction/branch/line/method/class = 100%)
                    # -Pproduction = Vaadin frontend production build saat package
                    ./mvnw -B clean verify -Pproduction \
                        -Dmaven.repo.local="$MAVEN_LOCAL_REPO"

                    # Jika prod.bundle baru dibangun ulang di atas dan target/classes/META-INF/VAADIN/webapp belum ikut,
                    # jalankan package tanpa clean agar aset production Vaadin masuk ke JAR akhir.
                    if [ ! -d target/classes/META-INF/VAADIN/webapp ]; then
                        ./mvnw -B package -Pproduction -DskipTests \
                            -Dmaven.repo.local="$MAVEN_LOCAL_REPO"
                    fi

                    echo "=== Build & Tests Passed ==="
                    ls -lh target/*.jar || true
                    ls -lh target/site/jacoco/jacoco.xml || true
                '''
            }

            post {
                always {
                    junit(
                        allowEmptyResults: true,
                        testResults: 'target/surefire-reports/*.xml'
                    )
                    archiveArtifacts(
                        artifacts: 'target/site/jacoco/**',
                        allowEmptyArchive: true
                    )
                }
            }
        }

        // ============================================================
        // TRIVY SECURITY SCAN
        // ============================================================
        stage('Trivy Security Scan') {
            agent {
                docker {
                    image 'aquasec/trivy:0.76.1'
                    reuseNode true

                    args '''
                        --entrypoint=""
                        -e HOME=/tmp
                        -e XDG_CACHE_HOME=/tmp/.cache
                        -v /var/jenkins_home/.m2:/var/jenkins_home/.m2
                    '''
                }
            }

            steps {
                sh '''
                    set -e

                    mkdir -p .trivy-cache || true

                    # Trivy Java analyzer membaca ~/.m2; HOME container = /tmp.
                    mkdir -p /tmp/.m2
                    ln -sfn "$MAVEN_LOCAL_REPO" /tmp/.m2/repository

                    echo "======================================"
                    echo "        TRIVY SECURITY SCAN"
                    echo "======================================"

                    trivy --version

                    trivy fs \
                        --cache-dir .trivy-cache \
                        --scanners vuln \
                        --severity HIGH,CRITICAL \
                        --offline-scan \
                        --skip-dirs qa \
                        --skip-dirs target \
                        --skip-dirs .mvn \
                        --skip-dirs node_modules \
                        --skip-dirs .trivy-cache \
                        --format sarif \
                        --output trivy-results.sarif \
                        --exit-code 1 \
                        .

                    ls -lh trivy-results.sarif
                '''
            }

            post {
                always {
                    recordIssues(
                        enabledForFailure: true,
                        failOnError: false,
                        tools: [
                            sarif(
                                id: 'trivy',
                                name: 'Trivy Security',
                                pattern: 'trivy-results.sarif'
                            )
                        ]
                    )
                }
            }
        }

        // ============================================================
        // PACKAGE APPLICATION (Spring Boot JAR + Vaadin Bundle)
        // ============================================================
        stage('Package Application') {
            agent {
                docker {
                    image 'eclipse-temurin:25-jdk'
                    reuseNode true
                    args '-u root'
                }
            }

            steps {
                sh '''
                    set -e

                    echo "======================================"
                    echo "       CREATING APPLICATION PACKAGE"
                    echo "======================================"

                    apt-get update -qq
                    apt-get install -y -qq zip unzip git >/dev/null

                    rm -f latest-app.zip app.jar

                    JAR="$(ls -1 target/*-SNAPSHOT.jar 2>/dev/null | grep -v '\\.original$' | head -n 1 || true)"
                    if [ -z "$JAR" ] || [ ! -f "$JAR" ]; then
                        echo "ERROR: Spring Boot JAR tidak ditemukan di target/"
                        ls -la target || true
                        exit 1
                    fi

                    echo "Using JAR: $JAR"
                    cp "$JAR" app.jar

                    git -c safe.directory="$PWD" archive --format=zip --output=latest-app.zip HEAD
                    if [ -d target/classes/META-INF/VAADIN ]; then
                        mkdir -p src/main/resources/META-INF
                        cp -r target/classes/META-INF/VAADIN src/main/resources/META-INF/
                        zip -qr latest-app.zip src/main/resources/META-INF/VAADIN target/classes/META-INF/VAADIN
                    fi
                    zip -q latest-app.zip "$JAR"

                    ls -lh latest-app.zip app.jar
                    unzip -l latest-app.zip
                '''
            }
        }

        // ============================================================
        // PUBLISH APPLICATION
        // ============================================================
        stage('Publish Application') {

            steps {
                archiveArtifacts(
                    artifacts: 'latest-app.zip,app.jar',
                    fingerprint: true,
                    allowEmptyArchive: false
                )

                script {
                    def appName = env.JOB_NAME
                        .replaceAll('[^a-zA-Z0-9._-]', '-')
                        .replaceAll('-+', '-')
                        .replaceAll('^-|-$', '')

                    def buildId = env.BUILD_NUMBER

                    echo "Application Name: ${appName}"
                    echo "Build ID: ${buildId}"

                    sh """
                        set -e

                        docker exec cicd-jenkins \\
                            mkdir -p \\
                            "/var/jenkins_home/userContent/applications/${appName}/${buildId}"

                        docker cp \\
                            latest-app.zip \\
                            "cicd-jenkins:/var/jenkins_home/userContent/applications/${appName}/${buildId}/latest-app.zip"

                        docker exec cicd-jenkins \\
                            ls -lh \\
                            "/var/jenkins_home/userContent/applications/${appName}/${buildId}/latest-app.zip"
                    """

                    def jenkinsBaseUrl = env.BUILD_URL
                        .substring(0, env.BUILD_URL.indexOf('/job/'))
                        .replace('localhost', 'host.docker.internal')

                    env.ARTIFACT_URL =
                        "${jenkinsBaseUrl}/userContent/applications/${appName}/${buildId}/latest-app.zip"

                    echo "Artifact URL: ${env.ARTIFACT_URL}"
                }
            }
        }

        // ============================================================
        // DEPLOY APPLICATION
        // ============================================================
        stage('Deploy Application') {
            agent {
                docker {
                    image 'curlimages/curl:8.15.0'
                    reuseNode true
                    args '--network cicd-network'
                }
            }

            steps {
                script {
                    echo "Artifact URL: ${env.ARTIFACT_URL}"

                    def redeployResponse = sh(
                        script: '''
                            set -e

                            curl -sS --fail-with-body \
                                -X POST "$URL_REDEPLOY" \
                                -H "Content-Type: application/json" \
                                -d "{
                                    \\"token_access\\": \\"$DEPLOY_TOKEN\\",
                                    \\"website_id\\": \\"$WEBSITE_ID\\",
                                    \\"source_url\\": \\"$ARTIFACT_URL\\",
                                    \\"source_type\\": \\"jenkins\\"
                                }"
                        ''',
                        returnStdout: true
                    ).trim()

                    echo "Redeploy Response: ${redeployResponse}"

                    def maxAttempts = 120
                    def attempt = 0
                    def deploymentStatus = 'IN_PROGRESS'

                    while (deploymentStatus == 'IN_PROGRESS') {
                        attempt++

                        if (attempt > maxAttempts) {
                            error("Deployment timeout. Status masih IN_PROGRESS setelah ${maxAttempts} percobaan.")
                        }

                        sleep time: 5, unit: 'SECONDS'

                        def progressResponse = sh(
                            script: '''
                                set -e

                                curl -sS --fail-with-body \
                                    -X POST "$URL_PROGRESS" \
                                    -H "Content-Type: application/json" \
                                    -d "{
                                        \\"token_access\\": \\"$DEPLOY_TOKEN\\",
                                        \\"website_id\\": \\"$WEBSITE_ID\\"
                                    }"
                            ''',
                            returnStdout: true
                        ).trim()

                        def json = readJSON text: progressResponse

                        deploymentStatus = json?.data?.status
                            ?.toString()
                            ?.toUpperCase()

                        if (!deploymentStatus) {
                            error("Response progress tidak memiliki data.status")
                        }

                        echo "Deployment Status (${attempt}/${maxAttempts}): ${deploymentStatus}"

                        if (deploymentStatus == 'SUCCESS') {
                            break
                        }

                        if (deploymentStatus == 'FAIL') {
                            def deploymentLog = json?.data?.log ?: 'Deployment gagal tanpa log.'
                            echo "Deployment Log: ${deploymentLog}"
                            error("Deployment gagal untuk website ${WEBSITE_ID}")
                        }
                    }

                    echo "Deployment PilahPintar selesai."
                }
            }
        }
    }

    post {
        always {
            archiveArtifacts(
                artifacts: 'trivy-results.sarif',
                allowEmptyArchive: true
            )
        }

        success {
            echo "Pipeline PilahPintar berhasil: ${env.ARTIFACT_URL ?: '(belum dipublikasikan)'}"
        }

        failure {
            echo "Pipeline PilahPintar gagal (${currentBuild.currentResult}). Periksa log stage yang gagal."
        }

        unstable {
            echo "Pipeline PilahPintar tidak stabil (${currentBuild.currentResult})."
        }
    }
}
