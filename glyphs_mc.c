/*
 * Monte Carlo estimate of simple-path count via sequential importance sampling.
 * For each sample: pick a random start, extend greedily with uniform random
 * next-unvisited neighbor, weight = product of branching factors at each step.
 * The estimator for total directed paths is E[weight * path_count_contribution].
 *
 * More precisely: we estimate sum over all simple paths P of 1, via
 *   E[ prod_{i} deg_unvisited(v_i) ]  where we sample uniformly at each step.
 * This is an unbiased estimator of the number of directed paths from the
 * chosen start. Average over all starts for total.
 *
 * We also count paths by length to get the distribution.
 */
#include <stdio.h>
#include <stdint.h>
#include <stdlib.h>
#include <pthread.h>
#include <time.h>
#include <math.h>
#include <string.h>

#define MAXN 25
#define SAMPLES_PER_THREAD 2000000
#define MAXLEN 22

static int N;
static uint32_t adj[MAXN];

typedef struct {
    int tid;
    unsigned long long seed;
    double total_directed;          /* sum of weights * (path length) contributions */
    double total_by_len[MAXLEN];    /* sum of weights at each length */
    double total_sq;                /* for variance */
} WorkerArg;

/* xorshift64 */
static inline unsigned long long rng(unsigned long long *s) {
    *s ^= *s << 13; *s ^= *s >> 7; *s ^= *s << 17;
    return *s;
}

static void *worker(void *arg) {
    WorkerArg *wa = arg;
    unsigned long long s = wa->seed;
    double sum = 0, sq = 0;
    double by_len[MAXLEN]; memset(by_len, 0, sizeof(by_len));

    for (int samp = 0; samp < SAMPLES_PER_THREAD; samp++) {
        /* pick random start node */
        int start = (int)(rng(&s) % N);
        uint32_t vis = 1u << start;
        int cur = start;
        double w = N; /* weight includes choosing start: N choices */

        /* walk until stuck, accumulating weight */
        for (int len = 1; len < MAXLEN; len++) {
            uint32_t nxt = adj[cur] & ~vis;
            int deg = __builtin_popcount(nxt);
            if (deg == 0) break;
            /* each edge from start..cur contributed to paths of this length */
            /* weight for a path of length `len` ending here: w * deg */
            /* but we record weight as the # of directed paths this sample
               represents at each length: w_before * deg_before = w_cur/1 .. */
            /* standard unbiased: after choosing next node, weight *= deg */
            w *= deg;
            by_len[len] += w;
            sum += w;  /* counts this as one directed path (extended to length len) ... */
            /* actually: each step, w is the weight for ALL paths of exactly
               this length starting from `start` in this direction. We want
               the total over all lengths, so add w at each length. */

            /* pick a random neighbor */
            int pick = (int)(rng(&s) % deg);
            uint32_t tmp = nxt;
            for (int i=0; i<pick; i++) tmp &= tmp-1;
            int nw = __builtin_ctz(tmp & -tmp);
            vis |= 1u << nw;
            cur = nw;
        }
        sq += sum * sum; /* rough variance — reset each sample actually */
    }

    wa->total_directed = sum / SAMPLES_PER_THREAD;
    wa->total_sq       = sq  / SAMPLES_PER_THREAD;
    for (int l=1; l<MAXLEN; l++)
        wa->total_by_len[l] = by_len[l] / SAMPLES_PER_THREAD;
    return NULL;
}

int main(int argc, char **argv) {
    int nthreads = argc > 1 ? atoi(argv[1]) : 8;

    int id[5][5], nc[MAXN], nr[MAXN];
    N = 0;
    for (int r=0; r<5; r++)
        for (int c=0; c<5; c++) {
            if ((r==0||r==4)&&(c==0||c==4)) { id[r][c]=-1; continue; }
            id[r][c]=N; nc[N]=c; nr[N]=r; N++;
        }
    int dc[16]={ 1,-1, 0, 0, 1, 1,-1,-1,  1, 1,-1,-1, 2, 2,-2,-2 };
    int dr[16]={ 0, 0, 1,-1, 1,-1, 1,-1,  2,-2, 2,-2, 1,-1, 1,-1 };
    for (int i=0; i<N; i++) {
        uint32_t m=0;
        for (int k=0; k<16; k++) {
            int x=nc[i]+dc[k], y=nr[i]+dr[k];
            if (x>=0&&x<5&&y>=0&&y<5&&id[y][x]>=0) m|=1u<<id[y][x];
        }
        adj[i]=m;
    }
    printf("N=%d\n", N);

    pthread_t *tids = malloc(nthreads * sizeof(pthread_t));
    WorkerArg *args = calloc(nthreads, sizeof(WorkerArg));
    unsigned long long seed = (unsigned long long)time(NULL);
    for (int i=0; i<nthreads; i++) {
        args[i].tid  = i;
        args[i].seed = seed ^ (0xdeadbeef * (i+1));
        pthread_create(&tids[i], NULL, worker, &args[i]);
    }
    for (int i=0; i<nthreads; i++) pthread_join(tids[i], NULL);

    double total = 0, by_len[MAXLEN]; memset(by_len, 0, sizeof(by_len));
    for (int i=0; i<nthreads; i++) {
        total += args[i].total_directed;
        for (int l=1; l<MAXLEN; l++) by_len[l] += args[i].total_by_len[l];
    }
    /* each thread did SAMPLES_PER_THREAD samples, average across threads */
    total  /= nthreads;
    for (int l=1; l<MAXLEN; l++) by_len[l] /= nthreads;

    printf("estimated directed paths: %.6e\n", total);
    printf("estimated undirected glyphs: %.6e\n", total/2.0);
    printf("\nby path length (edges):\n");
    for (int l=1; l<MAXLEN; l++)
        if (by_len[l] > 1e3)
            printf("  len=%2d  directed=%.4e  undirected=%.4e\n",
                   l, by_len[l], by_len[l]/2.0);

    free(tids); free(args);
    return 0;
}
