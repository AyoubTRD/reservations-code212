pipeline {
    agent any

    options {
        skipDefaultCheckout()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.COMMIT_CONSTRUIT = sh(script: 'git rev-parse HEAD', returnStdout: true).trim()
                }
            }
        }

        stage('Vérification Maven') {
            steps {
                sh 'mvn -B clean verify'
            }
            post {
                always {
                    junit 'target/surefire-reports/TEST-*.xml'
                }
                success {
                    recordCoverage(
                        tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                        qualityGates: [
                            [metric: 'LINE', baseline: 'PROJECT', threshold: 60.0, criticality: 'FAILURE'],
                            [metric: 'BRANCH', baseline: 'PROJECT', threshold: 60.0, criticality: 'FAILURE']
                        ]
                    )
                }
            }
        }

        stage('Compatibilité JDK') {
            parallel {
                stage('JDK 17') {
                    agent { docker { image 'maven:3.9.16-eclipse-temurin-17' } }
                    steps { verifierAvecJdk('17') }
                    post { always { junit 'target/surefire-reports/TEST-*.xml' } }
                }

                stage('JDK 21') {
                    agent { docker { image 'maven:3.9.16-eclipse-temurin-21' } }
                    steps { verifierAvecJdk('21') }
                    post { always { junit 'target/surefire-reports/TEST-*.xml' } }
                }
            }
        }

        stage('Analyse SonarQube') {
            steps {
                // Même workspace que Maven : target/classes et jacoco.xml sont déjà présents.
                withSonarQubeEnv('SonarQube-TP') {
                    sh '''
                        test -d target/classes && test -f target/site/jacoco/jacoco.xml
                        mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar \
                            -Dsonar.projectKey=reservations-code212 \
                            -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
                    '''
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Livraison de démonstration') {
            steps {
                sh 'echo "Livraison autorisée pour $(git rev-parse HEAD)" && ls -l target/reservations-1.0.0.jar'
            }
        }
    }
}

// Chaque JDK a son workspace (alloué par Jenkins) et son dépôt Maven, pour ne rien partager en parallèle.
void verifierAvecJdk(String jdk) {
    checkout scm
    sh label: "Versions JDK ${jdk}", script: '''
        test "$(git rev-parse HEAD)" = "$COMMIT_CONSTRUIT"
        echo "Commit $COMMIT_CONSTRUIT dans $WORKSPACE"
        java -version
        mvn -version
    '''
    sh label: "Tests JDK ${jdk}", script: "mvn -B -Dmaven.repo.local=/var/jenkins_home/.m2-jdk${jdk} clean verify"
}
