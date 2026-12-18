pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
    }

    tools {
        maven 'maven-3'
        jdk 'jdk-25'
    }

    environment {
        PROJECT_DIR = 'PLOMBA/plomba'
        NEXUS_URL = 'http://nexus:8081'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Check formatting') {
            steps {
                dir("${PROJECT_DIR}") {
                    sh 'mvn -B -s "$WORKSPACE/maven-settings.xml" spotless:check'
                }
            }
        }
        stage('Build and test') {
            steps {
                dir("${PROJECT_DIR}") {
                    sh 'mvn -B -s "$WORKSPACE/maven-settings.xml" clean verify'
                }
            }
        }
        stage('Deploy to Nexus') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'nexus-creds',
                                                  usernameVariable: 'NEXUS_USERNAME',
                                                  passwordVariable: 'NEXUS_PASSWORD')]) {
                    dir("${PROJECT_DIR}") {
                        sh 'mvn -B -s "$WORKSPACE/maven-settings.xml" deploy -DskipTests'
                    }
                }
            }
        }
        stage('Build image') {
            steps {
                script {
                   // image tag = SHA (ADR 7)
                    env.IMAGE = "${env.REGISTRY_HOST}/plomba-api:${sh(returnStdout: true, script: 'git rev-parse --short HEAD').trim()}"
                }
                dir("${PROJECT_DIR}") {
                    sh 'docker build -t "$IMAGE" .'
                }
            }
        }
        stage('Push image') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'nexus-creds',
                                                  usernameVariable: 'NEXUS_USERNAME',
                                                  passwordVariable: 'NEXUS_PASSWORD')]) {
                    sh 'echo "$NEXUS_PASSWORD" | docker login "$REGISTRY_HOST" -u "$NEXUS_USERNAME" --password-stdin'
                    // tags are immutable (disable redeploy)
                    sh 'docker manifest inspect "$IMAGE" > /dev/null 2>&1 && echo "Obraz $IMAGE jest już w rejestrze" || docker push "$IMAGE"'
                }
            }
        }
        stage('Deploy to k3s') {
            steps {
                withCredentials([file(credentialsId: 'k3s-deployer-kubeconfig', variable: 'KUBECONFIG')]) {
                    sh 'kubectl -n plomba set image deployment/api api="$IMAGE"'
                    sh 'kubectl -n plomba rollout status deployment/api --timeout=300s'
                }
            }
        }
        stage('Test /hello') {
            steps {
                sh 'curl -fsS https://139-99-100-8.sslip.io/hello'
            }
        }
    }

    post {
        always {
            sh 'docker logout "$REGISTRY_HOST" > /dev/null 2>&1 || true'
            sh '[ -n "$IMAGE" ] && docker image rm "$IMAGE" > /dev/null 2>&1 || true'

            // "Tests" in Jenkins
            junit allowEmptyResults: true, testResults: "${PROJECT_DIR}/target/surefire-reports/*.xml"

            // coverage report in Jenkins (JaCoCo)
            recordCoverage(
                tools: [[parser: 'JACOCO', pattern: "${PROJECT_DIR}/target/site/jacoco/jacoco.xml"]],
                sourceDirectories: [[path: "${PROJECT_DIR}/src/main/java"]]
            )

            // report from JaCoCo (HTML to download)
            archiveArtifacts artifacts: "${PROJECT_DIR}/target/site/jacoco/**", allowEmptyArchive: true
        }
        success {
            // Built app (.jar) to download
            archiveArtifacts artifacts: "${PROJECT_DIR}/target/*.jar", allowEmptyArchive: true, fingerprint: true
        }
    }
}