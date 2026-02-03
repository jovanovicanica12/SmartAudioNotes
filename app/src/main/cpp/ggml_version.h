#pragma once

// Neki ggml fajlovi ocekuju ove makroe.
// Ako nisu definisani od build sistema, ovako ih “zakrpimo”.
#ifndef GGML_VERSION
#define GGML_VERSION "unknown"
#endif

#ifndef GGML_COMMIT
#define GGML_COMMIT "unknown"
#endif