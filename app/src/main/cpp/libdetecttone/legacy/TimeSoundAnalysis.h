/* TimeSoundAnalysis.h
** Transform from TimeSoundEditor.h/c & TimeSoundAnalysisEditor.h/c in Praat 5.0.20
** Provide interfaces for setting params and computing pitch from sound
**
**
** Author: Chunming Wei
** Data: 2008.05.16, created
** CCNT lab ZJU
*/

#pragma once

#include "Sound.h"
#include "Pitch.h"
#include "Sound_to_Pitch.h"

enum kPitch_unit
{
	kPitch_unit_HERTZ,
	kPitch_unit_HERTZ_LOGARITHMIC,
	kPitch_unit_MEL,
	kPitch_unit_LOG_HERTZ,
	kPitch_unit_SEMITONES_1,
	kPitch_unit_SEMITONES_100,
	kPitch_unit_SEMITONES_200,
	kPitch_unit_SEMITONES_440,
	kPitch_unit_ERB
};

enum kTimeSoundAnalysisEditor_timeStepStrategy
{
	kTimeSoundAnalysisEditor_timeStepStrategy_AUTOMATIC = 1,
	kTimeSoundAnalysisEditor_timeStepStrategy_FIXED = 2,
	kTimeSoundAnalysisEditor_timeStepStrategy_VIEW_DEPENDENT = 3
};

enum kTimeSoundAnalysisEditor_pitch_analysisMethod
{
	kTimeSoundAnalysisEditor_pitch_analysisMethod_AUTOCORRELATION = 1,
	kTimeSoundAnalysisEditor_pitch_analysisMethod_CROSS_CORRELATION = 2
};

//struct TimeSoundEditor_sound {
//	/* KEEP IN SYNC WITH PREFS. */
//	Sound * data;
//	bool autoscaling;
//	double minimum, maximum;
//};

//struct FunctionEditor_pitch {
//	Pitch * data; bool show;
//	/* Pitch settings: */
//	double floor, ceiling;
//	enum kPitch_unit unit;
//	//enum kTimeSoundAnalysisEditor_pitch_drawingMethod drawingMethod;
//	/* Advanced pitch settings: */
//	double viewFrom, viewTo;
//	enum kTimeSoundAnalysisEditor_pitch_analysisMethod method;
//	bool veryAccurate;
//	long maximumNumberOfCandidates; double silenceThreshold, voicingThreshold;
//	double octaveCost, octaveJumpCost, voicedUnvoicedCost;
//	//struct { bool speckle; } picture;
//};

class TimeSoundAnalysis
{
private:
	///// struct FunctionEditor
	////double tmin, tmax;
	//double startWindow, endWindow;

	/// struct TimeSoundEditor_sound
	Sound * pSoundData;
	bool autoscaling;
	double minimum, maximum;

	double longestAnalysis;
	enum kTimeSoundAnalysisEditor_timeStepStrategy timeStepStrategy;
	double fixedTimeStep;
	//long numberOfTimeStepsPerView;
	//struct TimeSoundEditor_sound sound;
	//struct FunctionEditor_pitch pitch;

	/// struct FunctionEditor_pitch

	//bool show;
	/* Pitch settings: */
	double floor, ceiling;
	enum kPitch_unit unit;
	//enum kTimeSoundAnalysisEditor_pitch_drawingMethod drawingMethod;
	/* Advanced pitch settings: */
	double viewFrom, viewTo;
	enum kTimeSoundAnalysisEditor_pitch_analysisMethod method;
	bool veryAccurate;
	long maximumNumberOfCandidates; double silenceThreshold, voicingThreshold;
	double octaveCost, octaveJumpCost, voicedUnvoicedCost;

public:
	Pitch * pPitchData;
	/// default construction
	TimeSoundAnalysis(void);
	/// default destruction
	~TimeSoundAnalysis(void);

	//void Init(void);

	int Load_sound(const char * szSoundFile);
	int Save_pitch(const char * szPitchFile);
	/// Save pitch in simple format:
	/// dim
	/// f0
	/// f0
	/// ...
	int Save_pitch_simple(/*const char * szPitchFile*/);

	void TimeSoundAnalysis_prefs(double f, double ceil, double SThread, double VThread,
								double OCost, double OJumpCost);
	int computePitch_inside (void);
	void FunctionEditor_SoundAnalysis_computePitch (void);
	Sound * extractSound (double tmin, double tmax);


	//detection duration; add by weihli
	double DectionVoiceTime();
	//identify four tone; add by weihli
	int Identify(const char *featureFile = "test.txt");
	int  Interpolation();
	int  GetEnergy(double *E);
	void PostProcess();
	void killOctaveJumps();
	int ClearHeadTail(void);
	//void NormalizedPitch();

	void Alloc_sound(void);
	void Alloc_pitch(void);
	void Free_sound(void);
	void Free_pitch(void);
};
