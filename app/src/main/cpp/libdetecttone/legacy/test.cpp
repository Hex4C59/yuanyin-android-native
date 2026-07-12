#include "Sound.h"
#include "TimeSoundAnalysis.h"
#include <string>
#include <iostream>
#include <fstream>
#include "test.h"
#include "svm.h"

using namespace std;

int  DetectTone(const char * szSoundFile, int *label)
{
	return DetectToneWithResources(szSoundFile, "rang", "test.txt", "test.scale",
		"test.scale.model", label);
}

int  DetectToneWithResources(const char *szSoundFile, const char *rangeFile,
	const char *featureFile, const char *scaledFeatureFile,
	const char *modelFile, int *label)
{
	int ret = 0;

	TimeSoundAnalysis * pTimeSound = new TimeSoundAnalysis();
	pTimeSound->TimeSoundAnalysis_prefs(60.0, 300.0, 0.06, 0.45, 0.04, 0.2);


	if( (ret = pTimeSound->Load_sound(szSoundFile)) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->computePitch_inside()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	pTimeSound->killOctaveJumps();
	if( (ret = pTimeSound->Save_pitch_simple()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}


	if( (ret = pTimeSound->Interpolation()) != S_SUCC)
	{
		delete pTimeSound;
		return ret;
	}

	if((ret = pTimeSound->Identify(featureFile)) != S_SUCC)
	{
		delete pTimeSound;
		return ret;
	}
	delete pTimeSound;

	if ((ret = svm_scale(NULL, rangeFile, featureFile, scaledFeatureFile)) != S_SUCC)
		return ret;
	if ((ret = svm_predict_tone(scaledFeatureFile, modelFile, label)) != S_SUCC)
		return ret;

	return S_SUCC;

}

int  DetectVoiceDuration(const char *szSoundFile, double *duration)
{
	int ret = 0;

	TimeSoundAnalysis * pTimeSound = new TimeSoundAnalysis();
	pTimeSound->TimeSoundAnalysis_prefs(75.0, 500.0, 0.03, 0.45, 0.01, 0.35);

	//puts(strSoundFile.c_str());

	if( (ret = pTimeSound->Load_sound(szSoundFile)) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->computePitch_inside()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	pTimeSound->killOctaveJumps();
	if( (ret = pTimeSound->Save_pitch_simple()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}


	if( (ret = pTimeSound->Interpolation()) != S_SUCC)
	{
		delete pTimeSound;
		return ret;
	}

	*duration = pTimeSound->DectionVoiceTime();
	delete pTimeSound;
	return S_SUCC;
}

int   GetFrontEnd(const char *szSoundFile, float *front, float *end)
{
	int ret = 0;
	int f,e;
	double tmin, tmax;
	long i1, i2;
	TimeSoundAnalysis * pTimeSound = new TimeSoundAnalysis();
	pTimeSound->TimeSoundAnalysis_prefs(75.0, 500.0, 0.03, 0.45, 0.01, 0.35);

	if( (ret = pTimeSound->Load_sound(szSoundFile)) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->computePitch_inside()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->Save_pitch_simple()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->Interpolation()) != S_SUCC)
	{
		delete pTimeSound;
		return ret;
	}

	pTimeSound->ClearHeadTail();
	tmin = pTimeSound->pPitchData->GetXmin();
	tmax = pTimeSound->pPitchData->GetXmax();

	pTimeSound->pPitchData->Sampled_getWindowSamples(tmin, tmax, & i1, & i2);

	const int num = pTimeSound->pPitchData->num;
	f = 0;
	while(f < num && pTimeSound->pPitchData->pitch2[f] == 0)
	{
		f++;
	}
	e = num - 1;
	while(e >= 0 && pTimeSound->pPitchData->pitch2[e] == 0)
	{
		e--;
	}
	if(f >= num || f == e)
	{
		delete pTimeSound;
		return 0;
	}
	*front = (f + 1) * 0.01;
	*end = (e + 3) * 0.01;
	delete pTimeSound;
	return 1;
}

int  DetectVoiceStrength(const char *szSoundFile, double *energy)
{
	int ret = 0;

	TimeSoundAnalysis * pTimeSound = new TimeSoundAnalysis();
	pTimeSound->TimeSoundAnalysis_prefs(75.0, 600.0, 0.075, 0.45, 0.01, 0.35);


	if( (ret = pTimeSound->Load_sound(szSoundFile)) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->computePitch_inside()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	pTimeSound->killOctaveJumps();
	if( (ret = pTimeSound->Save_pitch_simple()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->Interpolation()) != S_SUCC)
	{
		delete pTimeSound;
		return ret;
	}
	//pTimeSound->NormalizedPitch();
	if((ret = pTimeSound->GetEnergy(energy)) != S_SUCC)
	{
		delete pTimeSound;
		return ret;
	}

	delete pTimeSound;
	return S_SUCC;
}


int   DetectVoicePitch(const char *sxSoundFile, double *dPitch)
{
	int ret = 0;

	 TimeSoundAnalysis * pTimeSound = new TimeSoundAnalysis();

	pTimeSound->TimeSoundAnalysis_prefs(75.0, 500.0, 0.03, 0.45, 0.01, 0.35);

	if( (ret = pTimeSound->Load_sound(sxSoundFile)) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->computePitch_inside()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

    pTimeSound->killOctaveJumps();
	if( (ret = pTimeSound->Save_pitch_simple()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	double dTotalPitch = 0.0;
	int nPitchNum = pTimeSound->pPitchData->num;
	int nNum = 0;
	Pitch* pPitch = pTimeSound->pPitchData;
	for(int i=0;i<nPitchNum;++i)
	{
		if(pPitch->pitch2[i] > 0)
		{
			dTotalPitch += pPitch->pitch2[i];
			nNum++;
		}

	}

	if (nNum == 0)
	{
		delete pTimeSound;
		return E_PITCH_LEN;
	}
	*dPitch = dTotalPitch/nNum;

	if(pTimeSound != NULL)
	{
		delete pTimeSound;
		pTimeSound = NULL;
	}

	return S_SUCC;

}


int   RMSilence(const char *szSoundFile, const char *szSoundFileSave, float *front, float *end)
{
	int ret = 0;
	int f,e;
	float *p;
	double tmin, tmax;
	long i1, i2;
	TWavHeader  hd1,hd2;
	TimeSoundAnalysis * pTimeSound = new TimeSoundAnalysis();
	int DataSize=0;
	FILE *fSrc, *fDes;
	short *pData, *pStart;
	int SData, EData;
	pTimeSound->TimeSoundAnalysis_prefs(75.0, 500.0, 0.075, 0.45, 0.01, 0.35);


	if( (ret = pTimeSound->Load_sound(szSoundFile)) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	if( (ret = pTimeSound->computePitch_inside()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}

	pTimeSound->killOctaveJumps();
	if( (ret = pTimeSound->Save_pitch_simple()) != S_SUCC )
	{
		delete pTimeSound;
		return ret;
	}
	pTimeSound->ClearHeadTail();
	tmin = pTimeSound->pPitchData->GetXmin();
	tmax = pTimeSound->pPitchData->GetXmax();

	pTimeSound->pPitchData->Sampled_getWindowSamples(tmin, tmax, & i1, & i2);

	p = pTimeSound->pPitchData->pitch2;
	f=-1;
	while(*p == 0 && f<i2)
	{
		p++;
		f++;
	}
	p = pTimeSound->pPitchData->pitch2+i2-1;
	e=i2-1;
	while(*p == 0 && e>0)
	{
		p--;
		e--;
	}
	if(f == e || f>=i2)
		return 0;
	*front = (f + 2) * 0.01;
	*end = (e + 3) * 0.01;
	printf("front:%f, end:%f\n", *front, *end);
	SData = (int)(*front * 16000);
	EData = (int)( *end * 16000);
	DataSize =EData - SData;//(int)( *end * 16000) - (int)(*front * 16000); //num of sample
	//DataSize *= 2;   //num of byte

	fSrc = fopen(szSoundFile, "rb");
	fDes = fopen(szSoundFileSave, "wb");
	if(!fSrc && !fDes)
	  {
	    //delete pData;
	    return 0;
	  }
	fread(&hd1, sizeof(TWavHeader), 1, fSrc);
	memcpy(&hd2, &hd1, sizeof(TWavHeader));
	//pData = new short[DataSize];
	hd2.rLen = DataSize + 36;
	hd2.wSampleLength = DataSize;
	printf("start:%d, end:%d", SData,EData);
	printf("dataSize:%d  sub :%d, all:%d\n", DataSize, (hd1.rLen - hd1.wSampleLength), hd1.wSampleLength);
	fwrite(&hd2, sizeof(TWavHeader), 1, fDes); //write wave header

	pStart = new short[SData];
	pData = new short[DataSize];
	fread(pStart, sizeof(short), SData, fSrc);
	fread(pData, sizeof(short), DataSize, fSrc);
	fwrite(pData, sizeof(short), DataSize, fDes);
	//fseek(fSrc, (44+(int)(*front * 32000)), SEEK_SET);
	//fread(pData, sizeof(short), hd1.wSampleLength, fSrc);
	//fwrite(pData, sizeof(short), hd1.wSampleLength, fDes);
	/*i = 0;
	while(!feof(fSrc))
	{
		fread(&pData, sizeof(short), 1, fSrc);
		i++;
		if(i >EData)
		{
			break;
		}
		else if(i >= SData)
		{
			fwrite(&pData, sizeof(short), 1, fDes);
		}
	}*/

	fclose(fSrc);
	fclose(fDes);
	delete[] pData;
	delete[] pStart;

	return 1;
}
