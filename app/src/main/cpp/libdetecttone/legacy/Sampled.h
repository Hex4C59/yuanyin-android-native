/* Sampled.h
** Transform from Sampled.h/c in Praat 5.0.20
** In praat Sampled inherits from Function, here we do not do that
**
**
** Sampled is a base class for sample
**
**
** Author: Chunming Wei
** Data: 2008.04.28, created
** CCNT lab ZJU
*/

#pragma once


class Sampled
{
private:
	///variable name may be changed
	long nx;	//nx points in a sample
	double dx;	//sample points are spaced apart by a constant distance dx
	double x1;	//first sample point is at x1

public:
	//default construction
	Sampled(void);
	//default destruction
	~Sampled(void);

	/// Get value at my z[ilevel][isamp]
	/// Note: must be overrided by derived class
	/// @param isamp - [in] the col index
	/// @param ilevel - [in] the row index
	/// unit may be deleted
	/// @return my z[ilevel][isamp] or NUMundefined
	virtual double getValueAtSample(long isamp, long ilevel, int unit);
};
