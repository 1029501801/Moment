import { defineConfig } from '@playwright/test'

export default defineConfig({
  testDir: './e2e',
  fullyParallel: false,
  workers: 1,
  timeout: 30_000,
  use: {
    baseURL: 'http://127.0.0.1:5173',
    channel: 'msedge'
  },
  projects: [
    {
      name: 'desktop',
      use: { viewport: { width: 1280, height: 900 } }
    },
    {
      name: 'mobile',
      use: { viewport: { width: 390, height: 844 } }
    }
  ],
  webServer: [
    {
      command: 'mvn -Pdev spring-boot:run',
      cwd: '../backend',
      url: 'http://127.0.0.1:8080/api/auth/csrf',
      reuseExistingServer: true,
      timeout: 120_000,
      env: {
        MOMENT_OWNER_EMAIL: 'owner@moment.local',
        MOMENT_OWNER_PASSWORD: 'local-browser-check',
        SPRING_DATASOURCE_URL: 'jdbc:h2:mem:moment-e2e;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1',
        SPRING_PROFILES_ACTIVE: 'dev'
      }
    },
    {
      command: 'npm run dev -- --host 127.0.0.1',
      cwd: '.',
      url: 'http://127.0.0.1:5173',
      reuseExistingServer: true,
      timeout: 60_000
    }
  ]
})
