package dev.bogda.drivenext.presentation.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import dev.bogda.drivenext.R
import dev.bogda.drivenext.databinding.FragmentMainBinding

class MainFragment : Fragment() {
    private var _binding: FragmentMainBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var mainNavController: NavController? = null
    private var destinationChangedListener: NavController.OnDestinationChangedListener? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val navHost = childFragmentManager.findFragmentById(R.id.main_nav_host) as NavHostFragment
        val navController = navHost.navController
        mainNavController = navController

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            openRootDestination(item.itemId, navController)
            true
        }

        binding.bottomNavigation.setOnItemReselectedListener { item ->
            openRootDestination(item.itemId, navController)
        }

        destinationChangedListener = NavController.OnDestinationChangedListener { _, destination, _ ->
            val menuItemId = when (destination.id) {
                R.id.favorites_fragment -> R.id.favorites_fragment
                R.id.details_fragment -> if (navController.previousBackStackEntry?.destination?.id ==
                    R.id.favorites_fragment
                ) R.id.favorites_fragment else R.id.home_fragment
                R.id.bookings_fragment,
                R.id.booking_details_fragment,
                R.id.settings_fragment,
                R.id.profile_fragment,
                R.id.connect_car_fragment -> R.id.settings_fragment
                else -> R.id.home_fragment
            }
            val inHostFlow = destination.parent?.id == R.id.host_graph
            binding.bottomNavigation.isVisible = !inHostFlow && destination.id !in setOf(
                R.id.host_success_fragment,
                R.id.rental_fragment,
                R.id.rental_success_fragment,
                R.id.bookings_fragment,
                R.id.booking_details_fragment
            )
            binding.bottomNavigation.menu.findItem(menuItemId).isChecked = true
        }.also(navController::addOnDestinationChangedListener)
    }

    private fun openRootDestination(
        destinationId: Int,
        navController: androidx.navigation.NavController
    ) {
        if (destinationId == R.id.home_fragment) {
            navController.popBackStack(R.id.home_fragment, false)
            return
        }

        navController.popBackStack(R.id.home_fragment, false)
        navController.navigate(
            destinationId,
            null,
            navOptions { launchSingleTop = true }
        )
    }

    override fun onDestroyView() {
        destinationChangedListener?.let { listener ->
            mainNavController?.removeOnDestinationChangedListener(listener)
        }
        destinationChangedListener = null
        mainNavController = null
        super.onDestroyView()
        _binding = null
    }
}
