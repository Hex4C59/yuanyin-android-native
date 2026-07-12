/* Pitch.h
** Transform from Pitch_def.h & Pitch.h/c in Praat 5.0.20
** In praat Pitch inherits from Sampled
**
**
** Pitch describes the pitch
**
**
** Author: Chunming Wei
** Data: 2008.04.29, created
** CCNT lab ZJU
*/

#pragma once

//#include <vector>
//#include "Sampled.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#include <assert.h>
#include "Common.h"

///@briefly this struct describes Pitch candidate
///
typedef struct {
	// The frequency of each candidate (Hertz), 0 means aperiodic or silent.
	// candidate[1].frequency is the frequency of the currently best candidate.
	double frequency;
	// The strength of each candidate, a real number between 0 and 1:
	// 0 means not periodic at all, 1 means perfectly periodic;
	// if the frequency of the candidate is 0, its strength is a real number
	// that represents the maximum periodicity that
	// can still be considered to be due to noise (e.g., 0.4).
	// candidate[1].strength is the strength of the currently best candidate.
	double strength;
} Pitch_Candidate;

///@briefly this struct describes a frame of pitch
///
typedef struct {
	double intensity;	// The relative intensity of each frame, a real number between 0 and 1.
	long nCandidates;	// Number of candidates in each time slice, including the unvoiced candidate.
	Pitch_Candidate * candidate;
} Pitch_Frame;

///@briefly this class describes the pitch
///
class Pitch
{
private:
	double m_dXmin;	// Start time (seconds).
	double m_dXmax;	//xmax > xmin, End time (seconds).
	long m_lNx;	//nx >= 1, Number of time slices.
	double m_dDx;	//dx > 0.0, Time step (seconds).
	double m_dX1;	// Centre of first time slice (seconds).
	double m_dCeiling;	// Candidates with a higher frequency are unvoiced.
	int m_iMaxnCandidates;	//maxnCandidates >= 1, Maximum number of candidates per time slice.
	Pitch_Frame * m_Frame;

public:
	//default construction
	Pitch(void);
	//default destruction
	~Pitch(void);

	/*
	Function:
		create an empty pitch contour (voiceless), or NULL if out of memory.
	Preconditions:
		tmax > tmin;
		nt >= 1;
		dt > 0.0;
		maxnCandidates >= 2;
	Postconditions:
		my xmin == tmin;
		my xmax == tmax;
		my nx == nt;
		my dx == dt;
		my x1 == t1;
		my ceiling == ceiling;
		my maxnCandidates == maxnCandidates;
		my frame [1..nt]. nCandidates == 1;
		my frame [1..nt]. candidate [1]. frequency == 0.0; // unvoiced
		my frame [1..nt]. candidate [1]. strength == 0.0; // aperiodic
		my frame [1..nt]. intensity == 0.0; // silent
	*/
	int k,num;                    //num of voice frame; add by weihli
	float *pitch, *pitch2;
	float EnergyRate;
	int Pitch_create (double tmin, double tmax, long nt, double dt, double t1,
	double ceiling, int maxnCandidates);

	/*
	Function:
		create space for a number of candidates; space already there is disposed of.
	Preconditions:
		nCandidates >= 1;
	Postconditions:
		my nCandidates == nCandidates;
		my candidate [1..nCandidates]. frequency == 0.0; // unvoiced
		my candidate [1..nCandidates]. strength == 0.0; // aperiodic
		my intensity == 0.0; // silent
	*/
	int Pitch_Frame_init (Pitch_Frame * pPitch_Frame, int nCandidates);

	///virtual method inherits from Sampled
	//virtual double getValueAtSample(long isamp, long ilevel, int unit);

	int Pitch_getMaxnCandidates (void);

	void Pitch_pathFinder (double silenceThreshold, double voicingThreshold, double octaveCost,
						   double octaveJumpCost, double voicedUnvoicedCost, double ceiling, int pullFormants);

	/// Get function
	Pitch_Frame * GetFrameAtI(long i) { return &m_Frame[i]; }
	int           GetMaxnCand() const { return m_iMaxnCandidates; }
	double        GetXmin() const     { return m_dXmin; }
	double        GetXmax() const     { return m_dXmax; }
	double        GetDx()	const     { return m_dDx; }

	/// Get the centre time of ith time slice
	double Sampled_indexToX (long i);

	/// Get index corresponding to xmin and xmax
	/// return the distance between ixmin and ixmax
	long Sampled_getWindowSamples (double xmin, double xmax, long *ixmin, long *ixmax);

	/// Get the f0 indexed by iframe in every frame
	double getValueAtSample (long iframe);

	//detection duration;add by weihli
	double DetectionDuration(int VoiceFrame, double TimeStep);

	//identify four tone; add by weihli
	int IdentityTone(float *freq, int k, const char *featureFile = "test.txt");
	void Pitch_killOctaveJumps (void);
	void smooth(float *x, float *y, float *a, int n, int m,
					float *dt1, float *dt2, float *dt3);
	/// Get the index of time x
	//long Sampled_xToLowIndex (double x);

private:
	/// Allocate memory for vector
	void * Alloc_vector(long elementSize, long lo, long hi);

	/// Free memory for vector
	void Free_vector(long elementSize, void *v, long lo);

};
