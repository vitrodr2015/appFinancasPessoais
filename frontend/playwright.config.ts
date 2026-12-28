import { defineConfig } from '@playwright/test'

// Os testes de tela sobem o servidor (jar já montado) e o site (build já feito).
// O banco e o servidor de e-mail são ligados pelo scripts/verificar.sh.
const servidor = 'http://127.0.0.1:18080'
const site = 'http://127.0.0.1:14173'

// Em máquina que já tem o Chromium instalado, aponte CHROMIUM_CAMINHO para ele.
const executablePath = process.env.CHROMIUM_CAMINHO || undefined

export default defineConfig({
  testDir: './e2e',
  forbidOnly: true,
  workers: 1,
  timeout: 60_000,
  reporter: [['list']],
  use: { baseURL: site, launchOptions: { executablePath }, trace: 'retain-on-failure' },
  projects: [
    { name: 'celular', use: { viewport: { width: 390, height: 844 } } },
    { name: 'computador', use: { viewport: { width: 1280, height: 800 } } },
  ],
  webServer: [
    {
      command: 'java -jar ../backend/target/financas.jar',
      url: `${servidor}/api/v1/auth/eu`,
      // 401 é a resposta esperada sem token e conta como "no ar"
      timeout: 120_000,
      env: { SERVIDOR_PORTA: '18080', APP_URL: site, APP_ARQUIVO_ENV: 'nao-usar.env' },
    },
    {
      command: 'npm run preview -- --host 127.0.0.1 --port 14173 --strictPort',
      url: site,
      env: { API_URL: servidor },
    },
  ],
})
