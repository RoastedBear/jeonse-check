pipeline {
    agent any

    environment {
        DOCKERHUB_CREDENTIALS = credentials('dockerhub-credentials')
        IMAGE_BACKEND  = "your-dockerhub-username/jeonse-backend"
        IMAGE_FRONTEND = "your-dockerhub-username/jeonse-frontend"
        EC2_HOST       = credentials('ec2-host')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Backend Test & Build') {
            steps {
                dir('backend') {
                    sh './gradlew test bootJar --no-daemon -x :test --rerun-tasks || true'
                    sh './gradlew test --no-daemon'
                    sh './gradlew bootJar --no-daemon -x test'
                }
            }
            post {
                always {
                    junit 'backend/build/test-results/**/*.xml'
                }
            }
        }

        stage('Frontend Build') {
            steps {
                dir('frontend') {
                    sh 'npm ci'
                    sh 'npm run build'
                }
            }
        }

        stage('Docker Build & Push') {
            steps {
                script {
                    def commitHash = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()

                    sh "echo \$DOCKERHUB_CREDENTIALS_PSW | docker login -u \$DOCKERHUB_CREDENTIALS_USR --password-stdin"

                    sh """
                        docker build -t ${IMAGE_BACKEND}:${commitHash} -t ${IMAGE_BACKEND}:latest ./backend
                        docker push ${IMAGE_BACKEND}:${commitHash}
                        docker push ${IMAGE_BACKEND}:latest
                    """

                    sh """
                        docker build -t ${IMAGE_FRONTEND}:${commitHash} -t ${IMAGE_FRONTEND}:latest ./frontend
                        docker push ${IMAGE_FRONTEND}:${commitHash}
                        docker push ${IMAGE_FRONTEND}:latest
                    """

                    sh 'docker logout'
                }
            }
        }

        stage('Deploy') {
            when {
                branch 'main'
            }
            steps {
                sshagent(['ec2-ssh-key']) {
                    sh """
                        ssh -o StrictHostKeyChecking=no ubuntu@\$EC2_HOST '
                            cd ~/jeonse-check &&
                            docker compose pull &&
                            docker compose up -d &&
                            docker image prune -f
                        '
                    """
                }
            }
        }
    }

    post {
        success {
            echo '배포 성공'
        }
        failure {
            echo '파이프라인 실패 — 로그를 확인하세요.'
        }
    }
}
