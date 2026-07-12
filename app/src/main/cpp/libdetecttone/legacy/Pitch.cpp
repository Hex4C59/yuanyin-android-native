#include "Pitch.h"
#include "NUMMatrix.h"
#include "NUM.h"
#include "Common.h"
#include <math.h>
#include <string.h>

Pitch::Pitch()
{
	m_dXmin			  = 0.0;
	m_dXmax			  = 0.0;
	m_lNx			  = 0;
	m_dDx			  = 0.0;
	m_dX1			  = 0.0;
	m_dCeiling		  = 0.0;
	m_iMaxnCandidates = 0;

	//m_Frame->candidate = NULL;
	m_Frame			  = NULL;
	pitch             = NULL;
	pitch2            = NULL;
	k = 0;
	num = 0;
}

Pitch::~Pitch()
{
	delete[] pitch;
	delete[] pitch2;
	pitch = NULL;
	pitch2 = NULL;

	if(m_Frame != NULL)
	{
		for(long i = 1; i < m_lNx; i++)
		{
			if(m_Frame[i].candidate != NULL)
				Free_vector(sizeof(Pitch_Candidate), m_Frame[i].candidate, 1);
			m_Frame[i].candidate = NULL;
		}
			//m_Frame->candidate = NULL;
		Free_vector(sizeof(Pitch_Frame), m_Frame, 1);
		m_Frame = NULL;
	}
}

int Pitch::Pitch_Frame_init(Pitch_Frame * pPitch_Frame, int nCandidates)
{
	Free_vector(sizeof(Pitch_Candidate), pPitch_Frame->candidate, 1);
	if( !(pPitch_Frame->candidate = (Pitch_Candidate *)Alloc_vector(sizeof(Pitch_Candidate), 1, nCandidates)) )
		return E_MEM_ALLOC_VECTOR;
	pPitch_Frame->nCandidates = nCandidates;
	//pPitch_Frame->intensity = 0.0;
	return S_SUCC;
}

int Pitch::Pitch_create(double tmin, double tmax, long nt, double dt, double t1, double ceiling, int maxnCandidates)
{
	long it;
	m_dXmin			  = tmin;
	m_dXmax			  = tmax;
	m_lNx			  = nt;
	m_dDx			  = dt;
	m_dX1			  = t1;
	m_dCeiling		  = ceiling;
	m_iMaxnCandidates = maxnCandidates;

	if( !(m_Frame = (Pitch_Frame *)Alloc_vector(sizeof(Pitch_Frame), 1, nt)) )
		return E_MEM_ALLOC_VECTOR;

	/* Put one candidate in every frame (unvoiced, silent). */
	for (it = 1; it <= nt; it ++)
	{
		if( Pitch_Frame_init(&m_Frame[it],1) != S_SUCC)
			return E_MEM_ALLOC_VECTOR;
	}
	return S_SUCC;
}

int Pitch::Pitch_getMaxnCandidates()
{
	int result = 0;
	long i;
	for (i = 1; i <= m_lNx; i ++) {
		int nCandidates = m_Frame[i].nCandidates;
		if (nCandidates > result) result = nCandidates;
	}
	return result;
}

void Pitch::Pitch_pathFinder(double silenceThreshold, double voicingThreshold, double octaveCost,
							 double octaveJumpCost, double voicedUnvoicedCost, double ceiling, int pullFormants)
{
	long iframe;
	int icand, icand1, icand2, maxnCandidates = Pitch_getMaxnCandidates (), place;
	double maximum, value;
	double **delta;
	int **psi;
	double ceiling2 = pullFormants ? 2 * ceiling : ceiling;
	/* Next three lines 20011015 */
	double timeStepCorrection = 0.01 / m_dDx;
	octaveJumpCost *= timeStepCorrection;
	voicedUnvoicedCost *= timeStepCorrection;

	m_dCeiling = ceiling;
	delta = (double **)NUMMatrix::Alloc_matrix(sizeof(double), 1, m_lNx, 1, maxnCandidates);
	psi = (int **)NUMMatrix::Alloc_matrix(sizeof(int), 1, m_lNx, 1, maxnCandidates);
	if (! delta || ! psi) goto end;

	for (iframe = 1; iframe <= m_lNx; iframe ++) {
		Pitch_Frame * frame = & m_Frame [iframe];
		double unvoicedStrength = silenceThreshold <= 0 ? 0 :
			2 - frame->intensity / (silenceThreshold / (1 + voicingThreshold));
		unvoicedStrength = voicingThreshold + (unvoicedStrength > 0 ? unvoicedStrength : 0);
		for (icand = 1; icand <= frame->nCandidates; icand ++) {
			Pitch_Candidate * candidate = & frame->candidate [icand];
			int voiceless = candidate->frequency == 0 || candidate->frequency > ceiling2;
			delta [iframe] [icand] = voiceless ? unvoicedStrength :
				candidate->strength - octaveCost * NUMlog2 (ceiling / candidate->frequency);
		}
	}

	/* Look for the most probable path through the maxima. */
	/* There is a cost for the voiced/unvoiced transition, */
	/* and a cost for a frequency jump. */

	for (iframe = 2; iframe <= m_lNx; iframe ++) {
		Pitch_Frame * prevFrame = & m_Frame [iframe - 1];
		Pitch_Frame * curFrame = & m_Frame [iframe];
		double *prevDelta = delta [iframe - 1], *curDelta = delta [iframe];
		int *curPsi = psi [iframe];
		for (icand2 = 1; icand2 <= curFrame -> nCandidates; icand2 ++) {
			double f2 = curFrame -> candidate [icand2]. frequency;
			maximum = -1e308;
			place = 0;
			for (icand1 = 1; icand1 <= prevFrame -> nCandidates; icand1 ++) {
				double f1 = prevFrame -> candidate [icand1]. frequency, transitionCost;
				int previousVoiceless = f1 <= 0 || f1 >= ceiling2;
				int currentVoiceless = f2 <= 0 || f2 >= ceiling2;
				if (previousVoiceless != currentVoiceless)   /* Voice transition. */
					transitionCost = voicedUnvoicedCost;
				else if (currentVoiceless)   /* Both voiceless. */
					transitionCost = 0;
				else   /* Both voiced; frequency jump. */
					transitionCost = octaveJumpCost * fabs (NUMlog2 (f1 / f2));
				value = prevDelta [icand1] - transitionCost + curDelta [icand2];
				if (value > maximum) {
					maximum = value;
					place = icand1;
				}
			}
			curDelta [icand2] = maximum;
			curPsi [icand2] = place;
		}
	}

	/* Find the end of the most probable path. */

	maximum = delta [m_lNx] [place = 1];
	for (icand = 2; icand <= m_Frame [m_lNx]. nCandidates; icand ++)
		if (delta [m_lNx] [icand] > maximum)
			maximum = delta [m_lNx] [place = icand];

	/* Backtracking: follow the path backwards. */

	for (iframe = m_lNx; iframe >= 1; iframe --) {
		Pitch_Frame * frame = & m_Frame [iframe];
		Pitch_Candidate help = frame -> candidate [1];
		frame -> candidate [1] = frame -> candidate [place];
		frame -> candidate [place] = help;
		place = psi [iframe] [place];   // This assignment is challenging to CodeWarrior 11.
	}

	/* Pull formants: devoice frames with frequencies between ceiling and ceiling2. */

	if (ceiling2 > ceiling) for (iframe = m_lNx; iframe >= 1; iframe --) {
		Pitch_Frame * frame = & m_Frame [iframe];
		Pitch_Candidate * winner = & frame -> candidate [1];
		double f = winner -> frequency;
		if (f > ceiling && f <= ceiling2) {
			for (icand = 2; icand <= frame -> nCandidates; icand ++) {
				Pitch_Candidate * loser = & frame -> candidate [icand];
				if (loser -> frequency == 0.0) {
					Pitch_Candidate help = * winner;
					* winner = * loser;
					* loser = help;
					break;
				}
			}
		}
	}

end:
	NUMMatrix::Free_matrix(sizeof(double), delta, 1, 1);
	NUMMatrix::Free_matrix(sizeof(int), psi, 1, 1);
}

double Pitch::Sampled_indexToX(long i)
{
	return m_dX1 + (i - 1) * m_dDx;
}

//long Pitch::Sampled_xToLowIndex(double x)
//{
//	return (long) floor ((x - m_dX1) / m_dDx) + 1;
//}

long Pitch::Sampled_getWindowSamples(double xmin, double xmax, long *ixmin, long *ixmax)
{
	double rixmin = 1.0 + ceil ((xmin - m_dX1) / m_dDx);
	double rixmax = 1.0 + floor ((xmax - m_dX1) / m_dDx);
	*ixmin = rixmin < 1.0 ? 1 : (long) rixmin;
	*ixmax = rixmax > (double) m_lNx ? m_lNx : (long) rixmax;
	if (*ixmin > *ixmax) return 0;
	return *ixmax - *ixmin + 1;
}

double Pitch::getValueAtSample(long iframe)
{
	double f = m_Frame [iframe]. candidate [1]. frequency;
	if (f <= 0.0 || f >= m_dCeiling) return 0.0;//NUMundefined;
	return f;
}


void * Pitch::Alloc_vector(long elementSize, long lo, long hi)
{
	char * result;
	assert(sizeof(char) == 1);
	for(;;)
	{
		if( !(result = (char *)calloc(hi - lo + 1, elementSize)) )
			return NULL;
		if (result -= lo * elementSize) break;
		(void) realloc (result + lo * elementSize, 1);
	}

	//m_Frame->candidate = (Pitch_Candidate *)result;
	//result = NULL;

	return result;
}

void Pitch::Free_vector(long elementSize, void *v, long lo)
{
	char *dum;
	if (! v) return;
	dum = (char *) v + lo * elementSize;
	free(dum);
	dum = NULL;
}

//detection duration; add by weihli
double Pitch::DetectionDuration(int VoiceFrame, double TimeStep)
{
	double duration;
	//printf("%d  %f\n", VoiceFrame, TimeStep);
	duration = (double)(VoiceFrame * TimeStep);
	//printf("duration: %f", duration);
	return duration;
}

//identify four tone; add by weihli
int Pitch::IdentityTone(float *freq, int k, const char *featureFile)
{
	FILE *fp;
	int n,i;
	float *x;
	float coe[3],dt[3];
	float feature[6];


	if(k<3)
	{
		return E_PITCH_LEN;
	}


	fp = fopen(featureFile,"w");
	if(fp == NULL)
	{
		printf("open file error\n");
		return E_OPEN_FILE_ERROR;//exit(1);
	}



	if(k<6)
	{
		float *t = new float[k];
		for(i=0; i<k; i++)
		{
			t[i] = (float)(i+1);
		}
		smooth(t,freq,coe,k,2,&dt[0],&dt[1],&dt[2]);
		for(i=k; i<6; i++)
		{
			freq[k] = coe[1] * (k+1) + coe[0];
		}
		k = 6;
		delete[] t;
	}

	x = new float[k];
	for(i=0; i<k; i++)
	{
		x[i] = (float)(i+1);
	}

	n = k / 3;
	k = n * 3;

	smooth(x, freq, coe, n, 2, &dt[0], &dt[1], &dt[2]);
	feature[0] = coe[1];
	feature[1] = dt[2];

	smooth(&x[n], &freq[n], coe, n, 2, &dt[0], &dt[1], &dt[2]);
	feature[2] = coe[1];
	feature[3] = dt[2];

	smooth(&x[2*n], &freq[2*n], coe, n, 2, &dt[0], &dt[1], &dt[2]);
	feature[4] = coe[1];
	feature[5] = dt[2];

	fprintf(fp,"4 1:%f 2:%f 3:%f 4:%f 5:%f 6:%f\n",feature[0],feature[1],
		    feature[2], feature[3], feature[4], feature[5]);

	delete[] x;
	fclose(fp);
	return S_SUCC;

}

void Pitch::Pitch_killOctaveJumps () {
	//Pitch thee = Pitch_create (my xmin, my xmax, my nx, my dx, my x1, my ceiling, 2);
	long i, nVoiced = 0, nUp = 0;
	double lastFrequency = 0;
	double *freq = new double[m_lNx+1];

	memset(freq, 0, sizeof(double) * (m_lNx+1));
	//if (! thee) return NULL;
	for (i = 1; i <= m_lNx; i ++) {
		double f = m_Frame [i]. candidate [1]. frequency;
		/*thy frame [i]. candidate [1]. strength*///freq[i] = m_Frame[i].candidate[1].strength;
		if (f > 0.0 && f < m_dCeiling) {
			nVoiced ++;
			if (lastFrequency != 0.0)
			{
				double fmin = lastFrequency * 0.7071, fmax = 2.0 * fmin;
				if(f<fmin || f>fmax)
				{
						while (f < fmin) { f *= 2.0; nUp ++; }
						while (f > fmax) { f *= 0.5; nUp --; }
				}

			}
			lastFrequency = /*thy frame [i]. candidate [1]. frequency*/freq[i] = f;
		}
	}
	m_dCeiling *= 2;
	//thy ceiling *= 2;   /* Make room for some octave jumps. */
	while (nUp > nVoiced / 2) {
		for (i = 1; i <= m_lNx; i ++)
			/*thy frame [i]. candidate [1]. frequency*/freq[i] *= 0.5;
		nUp -= nVoiced;
	}
	while (nUp < - nVoiced / 2) {
		for (i = 1; i <= m_lNx; i ++)
			/*thy frame [i]. candidate [1]. frequency*/freq[i] *= 2.0;
		nUp += nVoiced;
	}

	for(i=1; i<=m_lNx; i++)
	{
		m_Frame[i].candidate[1].frequency = freq[i];
	}
	delete[] freq;
	//return thee;
}


void Pitch::smooth(float *x, float *y, float *a, int n,
				   int m, float *dt1, float *dt2, float *dt3)
{
	//
	//float   *x;/*实型一维数组，输入参数，存放节点的xi值*/
	//
	//float   *y; /*实型一维数组，输入参数，存放节点的yi值*/
	//
	//float   *a; /*双精度实型一维数组，长度为m。返回m一1次拟合多项式的m个系数*/
	//
	//int   n;   /*整型变量，输入参数，给定数据点的个数*/
	//
	//int   m;   /*整型变量，输入参数，拟合多项式的项数*/
	//
	//float   *dt1; /*实型变量，输出参数，拟合多项式与数据点偏差的平方和*/
	//
	//float   *dt2; /*实型变量，输出参数，拟合多项式与数据点偏差的绝对值之和*/
	//
	//float   *dt3; /*实型变量，输出参数，拟合多项式与数据点偏差的绝对值最大值*/

	int   i,j,k;
	float   *s,*t,*b,z,d1,p,c,d2,g,q,dt;

	/*分别为s,t,b分配存贮空间*/

	s   =   (float  *)calloc(n,sizeof(float));
	t   =   (float  *)calloc(n,sizeof(float));
	b   =   (float  *)calloc(n,sizeof(float));
	if((s  ==  NULL) && (t == NULL) && (b == NULL))
	{
		printf( "内存分配失败\n ");
		return;//exit(0);
	}

	z  =  0.0;

	for(i=1;i <=n;i++)
		z += x[i-1];  /*z为各个x的平均值*/
	z /= n;

	b[0] = 1;
	d1 = (float)n;
	p = 0;
	c = 0;
	for(i=1;i <=n;i++)
	{
		p=p+x[i-1]-z;
		c=c+y[i-1];
	}
	c /= d1;
	p /= d1;
	*dt3 = c;
	a[0]=c*b[0];

	if(m> 1)
	{
		t[1]=1;
		t[0]=-p;
		d2=0;
		c=0;
		g=0;

		for(i=1;i <=n;i++)
		{
			q=x[i-1]-z-p;
			d2=d2+q*q;
			c=y[i-1]*q+c;
			g=(x[i-1]-z)*q*q+g;
		}

		c=c/d2;
		p=g/d2;
		q=d2/d1;
		d1=d2;
		a[1]=c*t[1];
		a[0]=c*t[0]+a[0];
	}

	for(j=3; j<= m; j++)
	{
		s[j-1]=t[j-2];
		s[j-2]=-p*t[j-2]+t[j-3];

		if(j >= 4)
		for(k=j-2; k>=2; k--)
			s[k-1]=-p*t[k-1]+t[k-2]-q*b[k-1];

		s[0]=-p*t[0]-q*b[0];
		d2=0;
		c=0;
		g=0;

		for(i=1; i<=n; i++)
		{
			q=s[j-1];
			for(k=j-1; k>=1; k--)
				q=q*(x[i-1]-z)+s[k-1];

			d2 = d2 + q * q;
			c = y[i-1] * q + c;
			g = (x[i-1] - z) * q * q + g;
		}

		c = c/d2;
		p = g/d2;
		q = d2/d1;
		d1 = d2;
		a[j-1] = c*s[j-1];
		t[j-1] = s[j-1];
		for(k=j-1; k>=1; k--)
		{
			a[k-1] = c * s[k-1] + a[k-1];
			b[k-1] = t[k-1];
			t[k-1] = s[k-1];
		}

	}

	*dt1=0;
	*dt2=0;
	//*dt3=0;

	for(i=1; i<=n; i++)
	{
		q=a[m-1];
		for(k=m-1; k>=1; k--)
			q = q*(x[i-1]-z) + a[k-1];

		dt = q - y[i-1];
		/*if(fabs(dt)> *dt3)
			*dt3 = (float)fabs(dt); */

		*dt1 = *dt1 + dt * dt;
		*dt2 = *dt2 + (float)fabs(dt);
	}

	/*释放存储空间*/

	free(s);
	free(t);
	free(b);
}
