#include "TimeSoundAnalysis.h"
#include "NUMmachar.h"
#include "Common.h"
#include <fstream>
#include <stdlib.h>
#include <math.h>
#include <istream>

using namespace std;

extern pMachar_Table NUMfpp;

TimeSoundAnalysis::TimeSoundAnalysis()
{
	longestAnalysis = 0.0;
	timeStepStrategy = kTimeSoundAnalysisEditor_timeStepStrategy_AUTOMATIC;
	fixedTimeStep = 0.0;

	pSoundData = NULL;
	autoscaling = false;
	minimum = 0.0;
	maximum = 0.0;

	pPitchData = NULL;
	floor = ceiling = 0.0;
	unit = kPitch_unit_HERTZ;
	viewFrom = viewTo = 0.0;
	method = kTimeSoundAnalysisEditor_pitch_analysisMethod_AUTOCORRELATION;
	veryAccurate = false;
	maximumNumberOfCandidates = 0;
	silenceThreshold = voicingThreshold = 0.0;
	octaveCost = octaveJumpCost = voicedUnvoicedCost = 0.0;
}

TimeSoundAnalysis::~TimeSoundAnalysis()
{
	Free_sound();
	Free_pitch();
}

//void TimeSoundAnalysis::Init()
//{
//	Alloc_memory();
//}

void TimeSoundAnalysis::TimeSoundAnalysis_prefs(double f, double ceil, double SThread, double VThread,
												double OCost, double OJumpCost)
{
	longestAnalysis = 20.0;	//seconds
	timeStepStrategy = kTimeSoundAnalysisEditor_timeStepStrategy_AUTOMATIC;
	fixedTimeStep = 0.01;	//seconds

	autoscaling = true;
	minimum = 0.0;
	maximum = 0.0;

	floor = f;//75.0;
	ceiling = ceil;//400.0;
	unit = kPitch_unit_HERTZ;
	viewFrom = viewTo = 0.0; //auto
	method = kTimeSoundAnalysisEditor_pitch_analysisMethod_AUTOCORRELATION;
	veryAccurate = false;
	maximumNumberOfCandidates = 15;
	silenceThreshold = SThread;//0.06;
	voicingThreshold = VThread;//0.45;
	octaveCost = OCost;//0.04;
	octaveJumpCost = OJumpCost;//0.2;
	voicedUnvoicedCost = 0.14;

	/*
	 Initialize numerical libraries.
	*/
	if (! NUMfpp) NUMmachar ();
}

int TimeSoundAnalysis::Load_sound(const char *szSoundFile)
{
	int ret;
	Free_sound();
	Alloc_sound();
	if( (ret = pSoundData->Sound_readFromSoundFile(szSoundFile)) != S_SUCC )
		return ret;
	return S_SUCC;
}

int TimeSoundAnalysis::Save_pitch(const char * szPitchFile)
{
	ofstream out;
	out.open(szPitchFile);
	if( !out.is_open() )
		return E_FILE_OPEN;

	out.setf(ios::fixed);
	out.setf(ios::showpoint);
	out.precision(6);

	double tmin, tmax;
	tmin = pPitchData->GetXmin();
	tmax = pPitchData->GetXmax();

	long i, i1, i2;
	pPitchData->Sampled_getWindowSamples(tmin, tmax, & i1, & i2);
	out << "Time_s	F0_Hz" << endl;
	for (i = i1; i <= i2; i ++)
	{
		double t = pPitchData->Sampled_indexToX(i);
		double f0 = pPitchData->getValueAtSample(i);

		out << (t == 0.0 ? 0 : t) << " ";
		if( f0 == NUMundefined )
			out << "--undefined--" << endl;
		else out << (f0 == 0.0 ? 0 : f0) << endl;
		//out << f0 << endl;
	}
	out.close();
	return S_SUCC;
}

int TimeSoundAnalysis::Save_pitch_simple(/*const char * szPitchFile*/)
{

	double tmin, tmax;
	tmin = pPitchData->GetXmin();
	tmax = pPitchData->GetXmax();

	long i, i1, i2;
	pPitchData->Sampled_getWindowSamples(tmin, tmax, &i1, &i2);
	//out << i2 << endl;

	pPitchData->pitch2 = new float[i2-i1+1];
	pPitchData->pitch = new float[i2-i1+1];
	pPitchData->num = i2 - i1 + 1;

	memset(pPitchData->pitch2, 0, sizeof(float) * pPitchData->num);
	memset(pPitchData->pitch, 0, sizeof(float) * pPitchData->num);

	for (i = i1; i <= i2; i ++)
	{
		double f0 = pPitchData->getValueAtSample(i);

		//out << (t == 0.0 ? 0 : t) << " ";

		//else out << (f0 == 0.0 ? 0 : f0) << endl;

		pPitchData->pitch2[i-i1] = f0;
		//printf("%f0  ", f0);
	/*	if((f0 > 1.0e-5) && (f0 != NUMundefined))
		{
			pPitchData->pitch2[i-i1] = f0;

			//printf("%f  ", f0);
		}
		else
		{
			pPitchData->pitch2[i-i1] = 0;
			continue;
		}*/
	}

	//out.close();
	//printf("1\n");
	return S_SUCC;
}

int TimeSoundAnalysis::computePitch_inside()
{
	int ret;
	Sound * sound = new Sound();
	double margin = veryAccurate ? 3.0 / floor : 1.5 / floor;
	int iVeryAccurate = veryAccurate ? 1 : 0;
	Free_pitch();
	Alloc_pitch();
	sound = extractSound (pSoundData->GetXmin() - margin, pSoundData->GetXmax() + margin);
	if (sound != NULL)
	{
		double pitchTimeStep = 0.0;	//default
		ret = Sound_to_Pitch::Sound_to_Pitch_any(pSoundData, pPitchData, pitchTimeStep, floor,
			(method == kTimeSoundAnalysisEditor_pitch_analysisMethod_AUTOCORRELATION ? 3.0 : 1.0),
			maximumNumberOfCandidates, (method - 1) * 2 + iVeryAccurate,
			silenceThreshold, voicingThreshold, octaveCost, octaveJumpCost, voicedUnvoicedCost, ceiling);


		delete sound;
		sound = NULL;
		return ret;

	}
	else return E_SOUND_EXTRACT;

}

Sound * TimeSoundAnalysis::extractSound(double tmin, double tmax)
{
	Sound * sound = new Sound();
	if (tmin < pSoundData->GetXmin()) tmin = pSoundData->GetXmin();
	if (tmax > pSoundData->GetXmax()) tmax = pSoundData->GetXmax();
	if( sound->Sound_extractPart(pSoundData, tmin, tmax, kSound_windowShape_RECTANGULAR, 1.0, true) != S_SUCC )
	{
		delete sound;
		sound = NULL;
		return NULL;
	}
	return sound;
}

void TimeSoundAnalysis::Alloc_sound()
{
	pSoundData = new Sound();
}

void TimeSoundAnalysis::Alloc_pitch()
{
	pPitchData = new Pitch();
}

void TimeSoundAnalysis::Free_sound()
{
	if(pSoundData != NULL)
	{
		delete pSoundData;
		pSoundData = NULL;
	}
}

void TimeSoundAnalysis::Free_pitch()
{
	if(pPitchData != NULL)
	{
		delete pPitchData;
		pPitchData = NULL;
	}
}

//detection duration; add by weihli
double TimeSoundAnalysis::DectionVoiceTime()
{
	double duration;
	//printf("%d  %f\n",pPitchData->k, pPitchData->GetDx());
	duration = pPitchData->DetectionDuration(pPitchData->k, pPitchData->GetDx());
	return duration;
}
//identify four tone; add by weihli
int TimeSoundAnalysis::Identify(const char *featureFile)
{
	int ret;
	//pPitchData->IdentityTone2(pPitchData->pitch, pPitchData->k);
	//pPitchData->IdentityTone(pPitchData->pitch, pPitchData->k);
	if( (ret = pPitchData->IdentityTone(pPitchData->pitch, pPitchData->k, featureFile)) != S_SUCC)
	{
		return ret;
	}
	return S_SUCC;
}

int TimeSoundAnalysis::Interpolation()
{
	int ret;
	int flag;
	int num;
	int k1, k2;
	int i,j;
	float *p = pPitchData->pitch2;
	float *p1 = pPitchData->pitch2;
	float *q = pPitchData->pitch;

	num = pPitchData->num;
	flag = 0;

	if(num < 2)
	{
		return E_SOUND_LEN;
	}
	if ( (ret = ClearHeadTail()) != S_SUCC)
	{
		return ret;
	}

	p = pPitchData->pitch2;
	k1 = 0;
	k2 = 0;
	for(i=0; i<num; )
	{
		while(i < num && *p == 0.0)
		{
			i++;
			p++;
		}
		if((p != NULL) && (i<num))
		{
			k2 = i;
		}
		else
			break;

		if(flag == 1)
		{
			for(j=k1; j<k2; j++)
			{
				*(p1+j) = (*(p1+k2) + (k2-j) * *(p1+j-1)) / (k2 - j+1);
			}
			flag = 0;
		}

		while(i < num && *p > 0.0)
		{
			//*p = pPitchData->GetMedian(p,9);
			i++; p++;
		}
		if((p != NULL) && (i<num))
		{
			k1 = i;
			flag = 1;
			//printf("End time:%fsec\n",k1*0.01);
		}
		else
			break;
	}

	pPitchData->k = 0;
	p = pPitchData->pitch2;
	for(i=0; i<num; i++)
	{
		if(*p > 0.0)
		{
			/*add new*/
			*q = *p;
			q++;
			pPitchData->k++;
		}
		p++;
	}

	if (pPitchData->k == 0)
	{
		return S_SUCC;
	}

	/*normalization f0*/
	q = pPitchData->pitch;
	float sum = 0.0;
	for(i=0; i< pPitchData->k; i++)
	{
		sum += *q;
		q++;
	}
	sum /= pPitchData->k;

	q = pPitchData->pitch;
	for(i=0; i< pPitchData->k; i++)
	{
		*q = *q / sum;
		q++;
	}

	return S_SUCC;
}

int TimeSoundAnalysis::GetEnergy(double *E)
{
	if (E == NULL || pSoundData == NULL || pPitchData == NULL)
	{
		return E_SOUND_LEN;
	}

	*E = 0.0;
	if (pPitchData->num < 1 || pPitchData->pitch2 == NULL)
	{
		return E_SOUND_LEN;
	}

	double maximumEnergy = 0.0;
	long voicedFrames = 0;
	for (long i = 0; i < pPitchData->num; i++)
	{
		if (pPitchData->pitch2[i] <= 0.0)
		{
			continue;
		}

		const long start = i * 60 + 1;
		const long end = start + 249;
		for (long j = start; j < end && j <= pSoundData->GetNx(); j++)
		{
			const double sample = pSoundData->GetZatXY(1, j);
			const double energy = sample * sample;
			if (maximumEnergy < energy)
			{
				maximumEnergy = energy;
			}
		}
		voicedFrames++;
	}

	if (voicedFrames == 0)
	{
		return E_SOUND_LEN;
	}

	double energy = maximumEnergy / 400;
	energy = 10 * log10(energy*pow(10.0,12.0));
	*E = energy;
	return S_SUCC;
	//printf("Average Energy(Normalize):%f\n",pPitchData->EnergyRate);
}

void TimeSoundAnalysis::killOctaveJumps()
{

	pPitchData->Pitch_killOctaveJumps();
}

int TimeSoundAnalysis::ClearHeadTail(void)
{
	int count,i;
	int  num;
	float *p;

	double tmin, tmax;
	tmin = pPitchData->GetXmin();
	tmax = pPitchData->GetXmax();

	long  i1, i2;
	pPitchData->Sampled_getWindowSamples(tmin, tmax, & i1, & i2);

	num = i2 - i1 +1;
	if(num < 2)
	{
		return E_SOUND_LEN;
	}

	p = pPitchData->pitch2;
	count = 0;
	for(i=0; i<num; i++)
	{
		if(*p > 0.0)
		{
			count++;
		}
		p++;
	}

	if(count < 21)
	{
		return S_SUCC;
	}
	p = pPitchData->pitch2;
	count = 0;


	float *pitchBegin = pPitchData->pitch2;
	float *pitchEnd = pitchBegin + num;
	while(p < pitchEnd && *p == 0.0)
	{
		p++;
	}

	while(p < pitchEnd && *p > 0.0)
	{
			//*p = pPitchData->GetMedian(p,9);
		p++;
		count++;
	}

	while(count < 5 && count > 0)
	{
		p--;
		count--;
		*p = 0.0f;
	}

	//detect end
	count = 0;
	p = pPitchData->pitch2 + num - 1;
	while(p >= pitchBegin && *p == 0.0)
	{
		p--;
	}
	while(p >= pitchBegin && *p > 0.0)
	{
		p--;
		count++;
	}

	while(count < 5 && count > 0)
	{
		p++;
		count--;
		*p = 0.0f;
	}

	return S_SUCC;
}
