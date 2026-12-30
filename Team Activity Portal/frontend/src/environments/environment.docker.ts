export const environment = {
    production: true,

    // nginx forwards /api to the backend container
    apiUrl: '/api',
    wsUrl: '/api/ws',
    useGateway: false,
    gatewayPort: 8080,

    hashRouting: false,
};
