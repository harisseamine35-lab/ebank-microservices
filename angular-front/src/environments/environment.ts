// Adresses du backend : tout passe par la gateway (port 9999).
// Les noms en majuscules sont ceux affichés dans Eureka (http://localhost:8761).
const gateway = 'http://localhost:9999';

export const environment = {
  accountsUrl: `${gateway}/EBANK-SERVICE/accounts`,
  customersUrl: `${gateway}/CUSTOMER-SERVICE/customers`,
  chatUrl: `${gateway}/EBANK-BOT/chat`,
  chatStreamUrl: `${gateway}/EBANK-BOT/chatStream`,
};
