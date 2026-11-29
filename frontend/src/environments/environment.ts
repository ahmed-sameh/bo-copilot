/**
 * Where the backend is. Every call goes to the api-gateway, never to a service port directly.
 * The gateway allows this app's origin (http://localhost:4200) in its CORS config.
 */
export const environment = {
  apiUrl: 'http://localhost:8080',
};
