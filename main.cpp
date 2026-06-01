#include <iostream>
#include <iomanip>
#include <array>
#include <cstdint>
#include <utility>
using namespace std;

using u32 = uint32_t;
using u64 = unsigned long long;

static constexpr int W = 5;
static constexpr int H = 5;
static constexpr int MAXN = 21;

static constexpr int MOVES[16][2] = {
    { 1,  0}, {-1,  0}, { 0,  1}, { 0, -1},
    { 1,  1}, { 1, -1}, {-1,  1}, {-1, -1},
    { 1,  2}, { 1, -2}, {-1,  2}, {-1, -2},
    { 2,  1}, { 2, -1}, {-2,  1}, {-2, -1}
};

array<u32, MAXN> adj{};
pair<int,int> coord[MAXN];
int id[W][H];

u64 total_directed = 0;

void dfs(int v, u32 visited) {
    u32 nxt = adj[v] & ~visited;

    while (nxt) {
        u32 b = nxt & -nxt;          // младший установленный бит
        nxt -= b;
        int w = __builtin_ctz(b);    // индекс вершины

        ++total_directed;            // путь длиной >= 1 ребро
        dfs(w, visited | b);
    }
}

int main() {
    ios::sync_with_stdio(false);
    cin.tie(nullptr);

    for (int r = 0; r < H; ++r)
        for (int c = 0; c < W; ++c)
            id[c][r] = -1;

    int N = 0;
    for (int r = 0; r < H; ++r) {
        for (int c = 0; c < W; ++c) {
            if ((c == 0 || c == 4) && (r == 0 || r == 4)) continue; // 4 угла
            id[c][r] = N;
            coord[N] = {c, r};
            ++N;
        }
    }

    for (int v = 0; v < N; ++v) {
        auto [c, r] = coord[v];
        u32 mask = 0;

        for (auto &mv : MOVES) {
            int nc = c + mv[0];
            int nr = r + mv[1];
            if (0 <= nc && nc < W && 0 <= nr && nr < H) {
                int w = id[nc][nr];
                if (w != -1) mask |= (u32(1) << w);
            }
        }
        adj[v] = mask;
    }

    long long deg_sum = 0;
    for (int v = 0; v < N; ++v)
        deg_sum += __builtin_popcount(adj[v]);

    cout << "nodes " << N
         << " avg deg " << fixed << setprecision(10)
         << (double)deg_sum / N << "\n";

    for (int s = 0; s < N; ++s) {
        dfs(s, u32(1) << s);
    }

    cout << "directed paths (>=1 edge): " << total_directed << "\n";
    cout << "undirected glyphs (>=1 edge): " << (total_directed / 2) << "\n";

    return 0;
}
