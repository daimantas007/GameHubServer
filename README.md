# GameHub Server - Paleidimo Instrukcija

## 🔧 Kas Reikia Įdiegti

### 1. Java Development Kit (JDK)
- **Versija**: JDK 17 arba naujesnė
- **Parsisiuntimas**: https://adoptium.net/
- **Patikrinimas**: Atidaryk terminalą ir parašyk:
  ```powershell
  java -version
  ```
  Turėtų parodyti versiją 17+

### 2. Docker Desktop
- **Parsisiuntimas**: https://www.docker.com/products/docker-desktop/
- **Įdiegimas**: Paleisk installer'į ir sekti instrukcijas
- **Patikrinimas**:
  ```powershell
  docker --version
  docker-compose --version
  ```

### 3. Git (jei dar neturi)
- **Parsisiuntimas**: https://git-scm.com/downloads

---

## 🚀 Paleidimas

### Žingsnis 1: Paleisti Duomenų Bazę (PostgreSQL + pgAdmin)

Atidaryk terminalą projekto aplanke ir parašyk:

```powershell
docker-compose up -d
```

**Kas vyksta?**
- Paleidžiami 2 konteineriai:
  - `gamehub_db` - PostgreSQL duomenų bazė (porta 5433)
  - `pgadmin` - Duomenų bazės valdymo sąsaja (porta 5050)

**Patikrinimas:**
```powershell
docker ps
```
Turėtum matyti 2 veikiančius konteinerius.

### Žingsnis 2: Paleisti Serverį

Projekto aplanke parašyk:

```powershell
.\gradlew.bat run
```

**Kas vyksta?**
- Gradle atsiunčia reikalingas bibliotekas (pirmą kartą gali užtrukti)
- Paleidžiamas Ktor serveris ant `http://localhost:8080`
- Automatiškai sukuriamos duomenų bazės lentelės (`users`, `favorites`)

**Serveris veikia, kai matai:**
```
Application started in X.XXX seconds.
Responding at http://0.0.0.0:8080
```

---

## 🎯 Kaip Naudotis

### A) API Endpoint'ai (per PowerShell)

#### 1. Registracija
```powershell
$body = @{ username = "jonas"; password = "slaptazodis123" } | ConvertTo-Json
Invoke-WebRequest -Uri "http://localhost:8080/auth/register" -Method Post -ContentType "application/json" -Body $body
```

#### 2. Prisijungimas
```powershell
$body = @{ username = "jonas"; password = "slaptazodis123" } | ConvertTo-Json
$response = Invoke-WebRequest -Uri "http://localhost:8080/auth/login" -Method Post -ContentType "application/json" -Body $body
$response.Content
```
**Išsaugok TOKEN** iš atsakymo!

#### 3. Paieška IGDB (žaidimų duomenų bazė)
```powershell
Invoke-WebRequest -Uri "http://localhost:8080/igdb/games/search?q=witcher&limit=5"
```

#### 4. Pridėti Žaidimą į Favorites
```powershell
$token = "ČIATAVO_JWT_TOKEN"
$body = @{ igdbGameId = 1942 } | ConvertTo-Json
Invoke-WebRequest -Uri "http://localhost:8080/favorites" -Method Post -ContentType "application/json" -Body $body -Headers @{ Authorization = "Bearer $token" }
```

#### 5. Gauti Savo Favorites (su pilna info)
```powershell
$token = "ČIATAVO_JWT_TOKEN"
Invoke-WebRequest -Uri "http://localhost:8080/favorites/resolved" -Headers @{ Authorization = "Bearer $token" }
```

### B) pgAdmin (Duomenų Bazės Naršyklė)

1. **Atidaryk naršyklėje**: http://localhost:5050

2. **Prisijunk**:
   - Email: `admin@example.com`
   - Password: `admin`

3. **Pridėk Serverį** (Add New Server):
   - **Name**: GameHubServer
   - **Host**: `gamehub_db`
   - **Port**: `5432`
   - **Username**: `gamehub`
   - **Password**: `gamehub`

4. **Naršyk Duomenis**:
   - Kairėje: `Servers → GameHubServer → Databases → gamehub → Schemas → public → Tables`
   - Dešinė pelės mygtukas ant lentelės → `View/Edit Data → All Rows`

---

## 📊 Duomenų Bazės Struktūra

### Lentelė: `users`
| Stulpelis | Tipas | Aprašymas |
|-----------|-------|-----------|
| id | INT (PK) | Automatinis ID |
| username | VARCHAR(50) | Unikalus vartotojo vardas |
| password_hash | VARCHAR(255) | BCrypt hash'uotas slaptažodis |
| role | VARCHAR(20) | `USER` arba `ADMIN` |
| created_at | BIGINT | Timestamp (epoch millis) |

### Lentelė: `favorites`
| Stulpelis | Tipas | Aprašymas |
|-----------|-------|-----------|
| id | INT (PK) | Automatinis ID |
| user_id | INT (FK) | Nuoroda į `users.id` |
| igdb_game_id | BIGINT | IGDB žaidimo ID |

**Unikalus apribojimas**: Vienas vartotojas negali pridėti to paties žaidimo dukart.

---

## 🛑 Kaip Sustabdyti

### Sustabdyti Serverį
Terminale spask `Ctrl + C`

### Sustabdyti Docker Konteinerius
```powershell
docker-compose down
```

**Ar ištrinti duomenis?** (jei nori viską išvalyti)
```powershell
docker-compose down -v
```

---

## ⚠️ Problemos?

### "Could not connect to database"
- Įsitikink, kad Docker veikia: `docker ps`
- Restart'ink: `docker-compose restart`

### "Port 8080 already in use"
- Kažkas jau naudoja portą 8080
- Sustabdyk kitą programą arba keisk portą `application.conf` faile

### "Invalid JWT token"
- Token'as galioja tik 24 valandas
- Prisijunk iš naujo (`/auth/login`) ir gauk naują token'ą

### pgAdmin neatsidaro
- Palaukti 15-20 sekundžių (lėtai startuoja)
- Patikrink: `docker logs gamehub-server-pgadmin-1`

---

## 📝 Test Credentials

Duomenų bazėje jau yra 2 test vartotojai:

| Username | Password | Role |
|----------|----------|------|
| deimantas | 123 | ADMIN |
| kappugg | 12345 | USER |

---

## 🔗 Naudingos Nuorodos

- **API Documentation**: Žiūrėk `src/main/kotlin/lt/deimantas/stankevicius/gamehubserver/routes/`
- **IGDB API Docs**: https://api-docs.igdb.com/
- **Exposed ORM**: https://github.com/JetBrains/Exposed

---

**Autorius**: Deimantas Stankevičius  
**Paskutinė atnaujinimo data**: 2026-01-05
