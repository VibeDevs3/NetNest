#ifndef NETNEST_REST_SERVER_H
#define NETNEST_REST_SERVER_H

#include "config.h"
#include <ESPAsyncWebServer.h>

class RestServer {
public:
    RestServer();
    void start(uint16_t port = NETNEST_HTTP_PORT);

private:
    AsyncWebServer _server;

    void setupRoutes();
};

extern RestServer g_rest_server;

#endif // NETNEST_REST_SERVER_H
