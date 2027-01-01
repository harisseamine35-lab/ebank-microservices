// Adresses du backend : tout passe par la gateway (port 8888).
const gateway = 'http://localhost:8888';

export const environment = {
  accountsUrl: `${gateway}/accounts`,
  customersUrl: `${gateway}/customers`,
  chatStreamUrl: `${gateway}/chat/stream`,
  creditsUrl: `${gateway}/credits`,
  analyticsUrl: `${gateway}/analytics/operations`,
  statementsUrl: `${gateway}/statements`,
  // Serveur de connexion
  keycloak: { url: 'http://localhost:8180', realm: 'ebank', clientId: 'ebank-angular' },
};
