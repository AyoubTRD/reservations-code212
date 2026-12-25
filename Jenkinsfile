pipeline {
    // Aucun agent global : l'attente d'approbation ne doit pas immobiliser d'exécuteur.
    agent none

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        timestamps()
    }

    environment {
        JAR = 'target/reservations-1.0.0.jar'
        PORT_DEMO = '8212'
    }

    stages {
        stage('Construction') {
            agent { label 'linux' }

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
                            agent { docker { image 'maven:3.9.16-eclipse-temurin-17'; label 'docker' } }
                            steps { verifierAvecJdk('17') }
                            post { always { junit 'target/surefire-reports/TEST-*.xml' } }
                        }

                        stage('JDK 21') {
                            agent { docker { image 'maven:3.9.16-eclipse-temurin-21'; label 'docker' } }
                            steps { verifierAvecJdk('21') }
                            post { always { junit 'target/surefire-reports/TEST-*.xml' } }
                        }
                    }
                }

                stage('Analyse SonarQube') {
                    when { expression { analyseSonarAutorisee() } }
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
                    when { expression { analyseSonarAutorisee() } }
                    steps {
                        timeout(time: 5, unit: 'MINUTES') {
                            waitForQualityGate abortPipeline: true
                        }
                    }
                }

                stage('Archivage du JAR') {
                    steps {
                        sh 'sha256sum "$JAR" | tee reservations.sha256'
                        archiveArtifacts artifacts: "${JAR},reservations.sha256", fingerprint: true
                        stash name: 'jar-valide', includes: "${JAR},reservations.sha256"
                    }
                }
            }
        }

        stage('Approbation') {
            when {
                beforeInput true
                branch 'main'
            }
            options { timeout(time: 5, unit: 'MINUTES') }
            input {
                message 'Promouvoir le JAR validé par ce build ?'
                ok 'Promouvoir'
                submitterParameter 'APPROBATEUR'
            }
            steps {
                echo "Promotion du commit ${env.COMMIT_CONSTRUIT} approuvée par ${APPROBATEUR}"
            }
        }

        stage('Promotion du JAR') {
            when {
                beforeAgent true
                branch 'main'
            }
            agent { label 'linux' }
            steps {
                deleteDir()
                unstash 'jar-valide'
                sh label: 'Vérifier puis lancer le JAR', script: '''#!/bin/bash
                    set -euo pipefail
                    sha256sum -c reservations.sha256

                    java -jar "$JAR" "$PORT_DEMO" > serveur.log 2>&1 &
                    pid=$!
                    trap 'kill "$pid" 2>/dev/null || true; wait "$pid" 2>/dev/null || true; echo "Serveur $pid arrêté"' EXIT

                    for essai in {1..20}; do
                        sleep 1
                        # Si le port est déjà pris, notre processus s'arrête : ne pas tester le serveur d'un autre.
                        kill -0 "$pid" 2>/dev/null || { echo "Le serveur s'est arrêté"; cat serveur.log; exit 1; }
                        statut=$(curl -s --max-time 2 -o health.txt -w '%{http_code}' "http://127.0.0.1:$PORT_DEMO/health" || true)
                        echo "Essai $essai : HTTP $statut"
                        if [ "$statut" = 200 ] && [ "$(cat health.txt)" = ok ]; then
                            echo "GET /health : HTTP 200, contenu ok"
                            exit 0
                        fi
                    done
                    echo "Aucune réponse valide après 20 essais"; cat serveur.log; exit 1
                '''
            }
        }
    }
}

// SonarQube Community n'analyse qu'une branche : une PR écraserait les résultats de main.
// BRANCH_NAME est absent du job simple reservations-ci, qui suit toujours main.
boolean analyseSonarAutorisee() {
    return env.BRANCH_NAME == null || env.BRANCH_NAME == 'main'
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
