// Package saku exists only to pin the backend's dependency set for now.
//
// No services or platform code exist yet. As real packages get implemented,
// move each import to its consumer and remove it from this file.
package saku

import (
	_ "github.com/MicahParks/keyfunc/v3"                 // JWKS-backed JWT verification
	_ "github.com/caarlos0/env/v11"                      // env config parsing
	_ "github.com/danielgtaylor/huma/v2"                 // REST framework + OpenAPI
	_ "github.com/danielgtaylor/huma/v2/adapters/humachi"
	_ "github.com/go-chi/chi/v5"                         // HTTP router
	_ "github.com/golang-jwt/jwt/v5"                     // access token signing/verification
	_ "github.com/google/uuid"                           // IDs
	_ "github.com/jackc/pgx/v5"                          // Postgres driver + types
	_ "github.com/jackc/pgx/v5/pgconn"                   // Postgres error codes
	_ "github.com/jackc/pgx/v5/pgxpool"                  // connection pool
	_ "github.com/jackc/pgx/v5/stdlib"                   // database/sql adapter (goose)
	_ "github.com/nats-io/nats.go"                       // NATS / JetStream
	_ "github.com/pressly/goose/v3"                      // SQL migrations
	_ "github.com/prometheus/client_golang/prometheus"   // metrics
	_ "github.com/prometheus/client_golang/prometheus/collectors"
	_ "github.com/prometheus/client_golang/prometheus/promhttp"
	_ "go.uber.org/zap"                                  // structured logging
	_ "golang.org/x/time/rate"                           // per-device rate limits
	_ "google.golang.org/grpc"                           // internal RecordService RPC
	_ "google.golang.org/protobuf/proto"                 // proto runtime
)
