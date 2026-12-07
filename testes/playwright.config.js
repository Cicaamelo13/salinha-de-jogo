// Configuração dos testes da Salinha.
// Rode com "npm test" dentro da pasta testes/ (ele liga o Firebase de mentira antes).
const { defineConfig } = require('@playwright/test');

module.exports = defineConfig({
  testDir: '.',
  testMatch: '*.spec.js',
  timeout: 90_000,
  expect: { timeout: 20_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [['list'], ['html', { open: 'never', outputFolder: 'relatorio' }]],
  outputDir: 'resultados',
  use: {
    baseURL: 'http://127.0.0.1:5173',
    browserName: 'chromium',
    serviceWorkers: 'block',
    permissions: ['microphone', 'camera'],
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
    launchOptions: {
      args: [
        // microfone, câmera e "compartilhar tela" de mentira, sem perguntar nada
        '--use-fake-ui-for-media-stream',
        '--use-fake-device-for-media-stream',
        '--auto-accept-this-tab-capture',
        '--autoplay-policy=no-user-gesture-required',
      ],
    },
  },
  webServer: {
    command: 'node servidor.js',
    url: 'http://127.0.0.1:5173',
    reuseExistingServer: true,
    stdout: 'ignore',
  },
});
