//go:build android

// Copyright (C) MangaFold contributors. AGPL-3.0.
//
// Overlay file copied into the upstream checkout by scripts/build-go-engine.sh.
//
// A CGO_ENABLED=0 Go binary on Android cannot resolve names: the pure-Go
// resolver reads /etc/resolv.conf, which Android does not have, and falls back
// to 127.0.0.1:53 (golang/go#10714). This file points the resolver at the DNS
// servers the app passes in MANGAFOLD_DNS (taken from the active Android
// network), with public resolvers as a fallback. No upstream file is modified.
package main

import (
	"context"
	"net"
	"os"
	"strings"
	"time"
)

func init() {
	var servers []string
	for _, s := range strings.Split(os.Getenv("MANGAFOLD_DNS"), ",") {
		s = strings.TrimSpace(s)
		if s == "" {
			continue
		}
		if _, _, err := net.SplitHostPort(s); err != nil {
			s = net.JoinHostPort(strings.Trim(s, "[]"), "53")
		}
		servers = append(servers, s)
	}
	servers = append(servers, "1.1.1.1:53", "8.8.8.8:53")

	dialer := net.Dialer{Timeout: 5 * time.Second}
	net.DefaultResolver = &net.Resolver{
		PreferGo: true,
		Dial: func(ctx context.Context, network, _ string) (net.Conn, error) {
			var last error
			for _, s := range servers {
				c, err := dialer.DialContext(ctx, network, s)
				if err == nil {
					return c, nil
				}
				last = err
			}
			return nil, last
		},
	}
}
