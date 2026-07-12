/* Sound_to_Pitch.h
** Transform from Sound_to_Pitch.h/c in Praat 5.0.20
** In praat Sound_to_Pitch extracts pitch with autocorrelation method
**
**
** Author: Chunming Wei
** Data: 2008.04.29, created
** CCNT lab ZJU
*/

#pragma once

#include "Sound.h"
#include "Pitch.h"
#include "NUMfft.h"
#include "NUMMatrix.h"
#include "NUM.h"
//#include "Common.h"
//#include <math.h>
//#include <assert.h>

class Sound_to_Pitch
{
public:
	//default construction
	Sound_to_Pitch(void);
	//default destruction
	~Sound_to_Pitch(void);

	int Sound_to_Pitch_default (Sound me, double timeStep,
	double minimumPitch, double maximumPitch);

	int Sound_to_Pitch_ac (Sound me, double timeStep, double minimumPitch,
	double periodsPerWindow, int maxnCandidates, int accurate,
	double silenceThreshold, double voicingThreshold, double octaveCost,
	double octaveJumpCost, double voicedUnvoicedCost, double maximumPitch);

	static int Sound_to_Pitch_any (Sound * pSound, Pitch * pPitch,

	double dt,                 /* time step (seconds); 0.0 = automatic = periodsPerWindow / minimumPitch / 4 */
	double minimumPitch,       /* (Hertz) */
	double periodsPerWindow,   /* ac3 for pitch analysis, 6 or 4.5 for HNR, 1 for FCC */
	int maxnCandidates,        /* maximum number of candidates per frame */
	int method,                /* 0 or 1 = AC, 2 or 3 = FCC, 0 or 2 = fast, 1 or 3 = accurate */

	double silenceThreshold,   /* relative to purely periodic; default 0.03 */
	double voicingThreshold,   /* relative to purely periodic; default 0.45 */
	double octaveCost,         /* favours higher pitches; default 0.01 */
	double octaveJumpCost,     /* default 0.35 */
	double voicedUnvoicedCost, /* default 0.14 */
	double maximumPitch);      /* (Hertz) */
};
