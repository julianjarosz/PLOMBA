workspace "Plomba" "Zgłaszanie i artystyczne łatanie drobnych uszczerbków w przestrzeni miejskiej Warszawy" {

    !identifiers hierarchical

    model {
        mieszkaniec = person "Mieszkaniec" "Zgłasza miejsca ze zdjęciem i lokalizacją, głosuje, proponuje projekty artystyczne, dokumentuje realizację, śledzi status."
        admin = person "Administrator" "Zarządza aplikacją: weryfikuje zgłoszenia powyżej progu głosów, koryguje treści, zarządza użytkownikami. Nie wydaje decyzji prawnych."
        zarzadca = person "Zarządca przestrzeni" "Ma uprawnienia prawne: wydaje zgody na realizację projektów i określa dozwolone działania w lokalizacjach. Nie zarządza aplikacją."

        plomba = softwareSystem "Plomba" "Zbiera zgłoszenia i projekty, prowadzi wieloetapowy workflow z rolami, przechowuje rejestr operacji i decyzji." {
            # rejestr ADR
            !adrs adrs

            mobile = container "Aplikacja mobilna" "Jedyny kanał mieszkańca: zgłoszenia ze zdjęciem i lokalizacją, głosowanie, projekty, status." "React Native, TypeScript" "Mobile"
            web = container "Aplikacja webowa" "Panel administratora i zarządcy: weryfikacja, korekty, zgody, użytkownicy. Mapa zgłoszeń." "React, TypeScript" "Web Browser"

            api = container "API Plomby" "Workflow zgłoszeń i projektów, głosy, zgody, konta, rejestr operacji, wyszukiwanie pełnotekstowe i przestrzenne, adapter 19115." "Java, Spring Boot, REST" {

                group "Warstwa prezentacji" {
                    kontrolery = component "Kontrolery REST" "Endpointy dla aplikacji webowej i mobilnej. Walidacja wejścia, mapowanie DTO." "Spring Web MVC"
                    bezpieczenstwo = component "Bezpieczeństwo" "Uwierzytelnianie (własne konta + OIDC) i autoryzacja według ról." "Spring Security"
                }

                group "Warstwa domeny" {
                    konta = component "Konta i role" "Rejestracja, profile, role: Mieszkaniec, Administrator, Zarządca." "Spring Service"
                    wyszukiwanie = component "Wyszukiwanie" "Wyszukiwanie pełnotekstowe i przestrzenne (promień, dzielnica)." "Spring Service"
                    zgody = component "Zgody i reguły lokalizacji" "Decyzje zarządcy: zgody na projekty, dozwolone działania w lokalizacjach." "Spring Service"
                    zgloszenia = component "Zgłoszenia i projekty" "Workflow statusów, głosowanie z progiem, weryfikacja administratora, projekty i dokumentacja realizacji." "Spring Service"
                }

                group "Warstwa infrastruktury" {
                    repozytoria = component "Repozytoria" "Dostęp do danych, zapytania PostGIS i pełnotekstowe." "Spring Data JPA, Hibernate Spatial"
                    audyt = component "Rejestr operacji" "Zapisuje każdą operację i decyzję (kto, co, kiedy)." "Spring Events, JPA"
                    kolejka = component "Klient kolejki" "Publikuje zadania dla Serwisu zdjęć i AI, odbiera wyniki." "Spring AMQP"
                    email = component "Powiadomienia e-mail" "Wysyła e-maile o zmianie statusu." "Spring Mail"
                    adapter19115 = component "Adapter 19115" "Wymienny adapter: atrapa albo prawdziwe API 19115." "Java, port i adapter"
                    geo = component "Klient usług geo" "Geokodowanie adresów i sprawdzanie właściciela terenu." "Spring RestClient"
                }
            }

            broker = container "Kolejka komunikatów" "Asynchroniczna komunikacja między API a serwisami zdjęć i AI." "RabbitMQ" "Queue"

            zdjecia = container "Serwis zdjęć" "Przyjmuje, przechowuje i przetwarza zdjęcia (miniatury, kompresja, metadane). Może działać na osobnym serwerze." "Java, Spring Boot"

            ai = container "Serwis AI" "Jedno API dla walidacji, klasyfikacji, grupowania zgłoszeń i nakładki 2D. Wymienni dostawcy: zewnętrzne API albo własny model." "Python, FastAPI"

            db = container "Baza danych" "Użytkownicy, zgłoszenia, projekty, głosy, statusy, zgody, rejestr operacji. Indeksy pełnotekstowe i przestrzenne." "PostgreSQL, PostGIS" "Database"
            pliki = container "Magazyn plików" "Zdjęcia zgłoszeń, wizualizacje projektów, dokumentacja realizacji." "S3 (MinIO)" "Storage"
        }

        idp = softwareSystem "Dostawca tożsamości" "Zewnętrzne logowanie (OAuth2 / OIDC), np. Google." "External"
        mapy = softwareSystem "Serwis map" "Mapy i geokodowanie (np. OpenStreetMap)." "External"
        rejestr = softwareSystem "Rejestr gruntów" "Dane o właścicielu terenu (np. Geoportal / EGiB)." "External"
        powiadomienia = softwareSystem "Serwis e-mail" "Wysyła powiadomienia e-mail o zmianach statusów (SMTP)." "External"
        dostawcaAi = softwareSystem "Dostawca modeli AI" "Zewnętrzne API modeli (np. Claude API). Opcjonalne – zamiennik własnego modelu." "External"
        w19115 = softwareSystem "Warszawa 19115" "Miejski system zgłoszeń. Rozszerzenie: integracja przez wymienny adapter, początkowo atrapa." "External,Optional"

        # Osoby -> kontenery
        mieszkaniec -> plomba.mobile "Zgłasza, głosuje, proponuje projekty, śledzi status"
        admin -> plomba.web "Weryfikuje i koryguje zgłoszenia, zarządza użytkownikami"
        zarzadca -> plomba.web "Wydaje zgody, określa dozwolone działania"

        # Frontendy
        plomba.mobile -> plomba.api "Wywołuje" "JSON/HTTPS"
        plomba.web -> plomba.api "Wywołuje" "JSON/HTTPS"
        plomba.mobile -> plomba.zdjecia "Wysyła i pobiera zdjęcia" "HTTPS"
        plomba.web -> plomba.zdjecia "Wysyła i pobiera zdjęcia" "HTTPS"
        plomba.mobile -> idp "Loguje użytkownika" "OIDC"
        plomba.web -> idp "Loguje użytkownika" "OIDC"
        plomba.mobile -> mapy "Pobiera kafelki mapy" "HTTPS"
        plomba.web -> mapy "Pobiera kafelki mapy" "HTTPS"

        # API
        plomba.api -> plomba.db "Czyta i zapisuje" "JDBC"
        plomba.api -> plomba.broker "Publikuje zadania, odbiera wyniki" "AMQP"
        plomba.api -> idp "Weryfikuje tokeny" "OIDC/JWKS"
        plomba.api -> mapy "Geokoduje adresy" "HTTPS"
        plomba.api -> rejestr "Sprawdza właściciela terenu" "HTTPS"
        plomba.api -> powiadomienia "Wysyła e-maile o zmianie statusu" "SMTP"
        plomba.api -> w19115 "Przekazuje zgłoszenia (adapter)" "HTTPS"

        # C3: komponenty API Plomby
        plomba.web -> plomba.api.kontrolery "Wywołuje" "JSON/HTTPS"
        plomba.mobile -> plomba.api.kontrolery "Wywołuje" "JSON/HTTPS"
        plomba.api.kontrolery -> plomba.api.bezpieczenstwo "Sprawdza uprawnienia"
        plomba.api.bezpieczenstwo -> idp "Weryfikuje tokeny" "OIDC/JWKS"
        plomba.api.bezpieczenstwo -> plomba.api.konta "Pobiera role użytkownika"
        plomba.api.kontrolery -> plomba.api.konta "Używa"
        plomba.api.kontrolery -> plomba.api.wyszukiwanie "Używa"
        plomba.api.kontrolery -> plomba.api.zgody "Używa"
        plomba.api.kontrolery -> plomba.api.zgloszenia "Używa"
        plomba.api.zgody -> plomba.api.zgloszenia "Zmienia status projektu po decyzji"
        plomba.api.konta -> plomba.api.repozytoria "Czyta i zapisuje"
        plomba.api.wyszukiwanie -> plomba.api.repozytoria "Wykonuje zapytania"
        plomba.api.zgody -> plomba.api.repozytoria "Czyta i zapisuje"
        plomba.api.zgloszenia -> plomba.api.repozytoria "Czyta i zapisuje"
        plomba.api.zgloszenia -> plomba.api.audyt "Rejestruje operacje i decyzje"
        plomba.api.audyt -> plomba.api.repozytoria "Zapisuje wpisy"
        plomba.api.zgloszenia -> plomba.api.kolejka "Zleca przetwarzanie, dostaje wyniki"
        plomba.api.zgloszenia -> plomba.api.email "Zgłasza zmianę statusu"
        plomba.api.zgloszenia -> plomba.api.adapter19115 "Przekazuje zgłoszenia"
        plomba.api.zgloszenia -> plomba.api.geo "Geokoduje, sprawdza właściciela"
        plomba.api.repozytoria -> plomba.db "Czyta i zapisuje" "JDBC"
        plomba.api.kolejka -> plomba.broker "Publikuje zadania, odbiera wyniki" "AMQP"
        plomba.api.email -> powiadomienia "Wysyła e-maile" "SMTP"
        plomba.api.adapter19115 -> w19115 "Przekazuje zgłoszenia" "HTTPS"
        plomba.api.geo -> mapy "Geokoduje adresy" "HTTPS"
        plomba.api.geo -> rejestr "Sprawdza właściciela terenu" "HTTPS"

        # Serwis zdjęć
        plomba.zdjecia -> plomba.broker "Odbiera zadania, publikuje wyniki przetwarzania" "AMQP"
        plomba.zdjecia -> plomba.pliki "Zapisuje i odczytuje pliki" "S3 API"

        # Serwis AI
        plomba.ai -> plomba.broker "Odbiera zadania, publikuje wyniki analizy" "AMQP"
        plomba.ai -> plomba.pliki "Odczytuje zdjęcia, zapisuje nakładki" "S3 API"
        plomba.ai -> dostawcaAi "Wysyła zapytania do modelu (opcjonalnie)" "HTTPS"

        # Schemat wdrożenia
        produkcja = deploymentEnvironment "Produkcja" {

            telefon = deploymentNode "Telefon mieszkańca" "Aplikacja instalowana na telefonie." "iOS / Android" {
                mobileI = containerInstance plomba.mobile
            }

            przegladarka = deploymentNode "Komputer administratora lub zarządcy" "Panel w przeglądarce, pliki pobierane z serwera." "Przeglądarka internetowa" {
                webI = containerInstance plomba.web
            }

            ovh = deploymentNode "OVHcloud" "Dostawca serwera." "Chmura" {
                tags "Dostawca"
                vps = deploymentNode "Serwer VPS" "6 vCPU, 12 GB RAM. Firewall ufw i fail2ban: otwarte tylko porty 22, 80, 443." "Ubuntu LTS" {
                    docker = deploymentNode "Docker" "Wszystkie usługi jako kontenery, uruchamiane przez Docker Compose." "Docker Engine" {
                        proxy = infrastructureNode "Reverse proxy" "Jedyny punkt wejścia: HTTPS (Let's Encrypt), routing domen, limit rozmiaru plików, serwuje pliki aplikacji webowej. Panele CI tylko z zaufanych adresów." "Caddy" {
                            tags "Proxy"
                        }
                        app = deploymentNode "Sieć aplikacji" "Izolowana sieć Dockera dla usług Plomby." "Docker network" {
                            apiI = containerInstance plomba.api
                            zdjeciaI = containerInstance plomba.zdjecia
                            aiI = containerInstance plomba.ai
                            brokerI = containerInstance plomba.broker
                            dbI = containerInstance plomba.db
                            plikiI = containerInstance plomba.pliki
                        }
                        ci = deploymentNode "Sieć CI" "Izolowana sieć Dockera dla narzędzi CI, z limitami pamięci i procesora, wdrażanie przez SSH." "Docker network" {
                            jenkins = infrastructureNode "Jenkins" "CI: buduje, testuje i wdraża nowe wersje. Pobiera kod z GitHuba." "Jenkins LTS"
                            nexus = infrastructureNode "Nexus" "Repozytorium Mavena: wersje aplikacji i biblioteki." "Sonatype Nexus"
                        }
                    }
                }
            }

            zewnetrzne = deploymentNode "Usługi zewnętrzne" "Systemy innych dostawców." "Internet" {
                tags "Dostawca"
                idpI = softwareSystemInstance idp
                mapyI = softwareSystemInstance mapy
                rejestrI = softwareSystemInstance rejestr
                emailI = softwareSystemInstance powiadomienia
                dostawcaAiI = softwareSystemInstance dostawcaAi
                w19115I = softwareSystemInstance w19115
            }
        }

        # Wdrożenie: ruch użytkowników przez reverse proxy
        produkcja.telefon.mobileI -> produkcja.ovh.vps.docker.proxy "Wysyła zapytania i zdjęcia" "HTTPS"
        produkcja.przegladarka.webI -> produkcja.ovh.vps.docker.proxy "Pobiera panel, wysyła zapytania" "HTTPS"
        produkcja.ovh.vps.docker.proxy -> produkcja.ovh.vps.docker.app.apiI "Przekazuje zapytania API" "HTTP"
        produkcja.ovh.vps.docker.proxy -> produkcja.ovh.vps.docker.app.zdjeciaI "Przekazuje wysyłanie i pobieranie zdjęć" "HTTP"
        produkcja.ovh.vps.docker.proxy -> produkcja.ovh.vps.docker.ci.jenkins "Udostępnia panel i webhook GitHuba" "HTTP"
        produkcja.ovh.vps.docker.proxy -> produkcja.ovh.vps.docker.ci.nexus "Udostępnia panel" "HTTP"

        # Wdrożenie: CI
        produkcja.ovh.vps.docker.ci.jenkins -> produkcja.ovh.vps.docker.ci.nexus "Pobiera biblioteki, publikuje i pobiera wersje .jar" "HTTP"
        produkcja.ovh.vps.docker.ci.jenkins -> produkcja.ovh.vps.docker.app.apiI "Wdraża wersję z Nexusa przez SSH (użytkownik deploy)" "SSH" "SSH"
    }

    views {
        systemContext plomba "C1-Kontekst" {
            include *
            autolayout lr
        }

        # Jeden widok C2, układ ręczny (pozycje w workspace.json).
        # Logowanie i kafelki map z aplikacji są w modelu, ale ukryte, żeby nie krzyżować linii.
        container plomba "C2-Kontenery" {
            include *
            exclude "plomba.mobile -> idp"
            exclude "plomba.web -> idp"
            exclude "plomba.mobile -> mapy"
            exclude "plomba.web -> mapy"
        }

        # Jeden widok C3, układ ręczny: wiersze = warstwy, zewnętrzne zależności na dole.
        # Pokazuje też resztę systemu z C2, żeby C3 był przybliżeniem C2.
        component plomba.api "C3-API" {
            include *
            include mieszkaniec admin zarzadca plomba.zdjecia plomba.ai plomba.pliki dostawcaAi
            exclude "plomba.web -> idp"
            exclude "plomba.mobile -> idp"
            exclude "plomba.web -> mapy"
            exclude "plomba.mobile -> mapy"
        }

        deployment plomba "Produkcja" "C4-Wdrozenie" "Docelowe wdrożenie na jednym serwerze VPS. Usługi zewnętrzne (logowanie, mapy, e-mail, AI, 19115) – zob. C1 i C2. Obecnie Jenkins i Nexus działają tymczasowo na maszynie w Azure." {
            include *
            exclude "produkcja.telefon.mobileI -> produkcja.ovh.vps.docker.app.apiI"
            exclude "produkcja.telefon.mobileI -> produkcja.ovh.vps.docker.app.zdjeciaI"
            exclude "produkcja.przegladarka.webI -> produkcja.ovh.vps.docker.app.apiI"
            exclude "produkcja.przegladarka.webI -> produkcja.ovh.vps.docker.app.zdjeciaI"
            exclude produkcja.zewnetrzne.idpI
            exclude produkcja.zewnetrzne.mapyI
            exclude produkcja.zewnetrzne.rejestrI
            exclude produkcja.zewnetrzne.emailI
            exclude produkcja.zewnetrzne.dostawcaAiI
            exclude produkcja.zewnetrzne.w19115I
        }

        styles {
            element "Person" {
                shape Person
                background #08427b
                color #ffffff
            }
            element "Software System" {
                background #1168bd
                color #ffffff
            }
            element "Container" {
                background #438dd5
                color #ffffff
            }
            element "Mobile" {
                shape MobileDevicePortrait
            }
            element "Web Browser" {
                shape WebBrowser
            }
            element "Database" {
                shape Cylinder
            }
            element "Storage" {
                shape Folder
            }
            element "Queue" {
                shape Pipe
            }
            element "External" {
                background #999999
            }
            element "Component" {
                background #85bbf0
                color #000000
            }
            element "Group" {
                color #85bbf0
            }
            element "Optional" {
                border Dashed
            }
            element "Deployment Node" {
                stroke #888888
                strokeWidth 2
            }
            element "Infrastructure Node" {
                background #e0e0e0
                color #000000
            }
            element "Proxy" {
                shape Ellipse
            }
            element "Dostawca" {
                border dotted
            }
            relationship "SSH" {
                color #c62828
                thickness 3
                position 70
            }
        }
    }
    configuration {
        scope softwaresystem
    }
}
